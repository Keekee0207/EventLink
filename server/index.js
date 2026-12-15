import http from 'http';
import fs from 'fs';
import path from 'path';
import crypto from 'crypto';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// Load .env variables for local development without external dependencies
const envPath = path.join(__dirname, '../.env');
if (fs.existsSync(envPath)) {
  const envLines = fs.readFileSync(envPath, 'utf-8').split(/\r?\n/);
  for (const line of envLines) {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith('#')) continue;
    const eqIdx = trimmed.indexOf('=');
    if (eqIdx > 0) {
      const k = trimmed.slice(0, eqIdx).trim();
      const v = trimmed.slice(eqIdx + 1).trim();
      if (!process.env[k]) process.env[k] = v;
    }
  }
}

const PORT = process.env.PORT || 5000;
const GROQ_MODELS = ['openai/gpt-oss-120b', 'openai/gpt-oss-20b', 'qwen/qwen3.8-27b'];

function getGroqKeys() {
  const rawList = process.env.GROQ_API_KEYS || process.env.GROQ_API_KEY || '';
  return rawList
    .split(',')
    .map((k) => k.trim())
    .filter((k) => k.length > 0 && k !== 'your_groq_api_key_here');
}

async function callGroq(prompt) {
  const keys = getGroqKeys();
  if (keys.length === 0) {
    throw new Error('No GROQ_API_KEY configured on server.');
  }

  let lastError = null;
  for (const apiKey of keys) {
    for (const model of GROQ_MODELS) {
      try {
        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), 8000);
        const response = await fetch('https://api.groq.com/openai/v1/chat/completions', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${apiKey}`
          },
          signal: controller.signal,
          body: JSON.stringify({
            model,
            messages: [{ role: 'user', content: prompt }],
            temperature: 0.2
          })
        });
        clearTimeout(timeoutId);

        if (response.status === 429 || response.status === 503) {
          lastError = new Error(`Groq ${model} rate-limited (${response.status})`);
          continue;
        }
        if (!response.ok) {
          const errText = await response.text();
          lastError = new Error(`Groq ${model} error (${response.status}): ${errText}`);
          continue;
        }

        const data = await response.json();
        const text = data?.choices?.[0]?.message?.content;
        if (text && text.trim().length > 0) {
          return text.trim();
        }
      } catch (err) {
        lastError = err;
      }
    }
  }
  throw lastError || new Error('All Groq API keys/models failed.');
}
const DATA_DIR = path.join(__dirname, '../data');
const DB_FILE = path.join(DATA_DIR, 'users.json');

// Ensure data directory and JSON database exist
if (!fs.existsSync(DATA_DIR)) {
  fs.mkdirSync(DATA_DIR, { recursive: true });
}
if (!fs.existsSync(DB_FILE)) {
  fs.writeFileSync(DB_FILE, JSON.stringify([], null, 2), 'utf-8');
}

function readUsers() {
  try {
    const raw = fs.readFileSync(DB_FILE, 'utf-8');
    return JSON.parse(raw);
  } catch {
    return [];
  }
}

function writeUsers(users) {
  fs.writeFileSync(DB_FILE, JSON.stringify(users, null, 2), 'utf-8');
}

function hashPassword(password, salt) {
  return crypto.scryptSync(password, salt, 64).toString('hex');
}

function normalizePhone(p) {
  if (!p) return '';
  const digits = String(p).replace(/\D/g, '');
  return digits.length >= 10 ? digits.slice(-10) : digits;
}

function sendJson(res, statusCode, data) {
  res.writeHead(statusCode, {
    'Content-Type': 'application/json',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization'
  });
  res.end(JSON.stringify(data));
}

const server = http.createServer((req, res) => {
  // Handle CORS preflight
  if (req.method === 'OPTIONS') {
    res.writeHead(204, {
      'Access-Control-Allow-Origin': '*',
      'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
      'Access-Control-Allow-Headers': 'Content-Type, Authorization'
    });
    return res.end();
  }

  const parsedUrl = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  const pathname = parsedUrl.pathname;

  // Health check endpoint
  if (pathname === '/api/health' && req.method === 'GET') {
    const users = readUsers();
    return sendJson(res, 200, {
      status: 'healthy',
      service: 'EventLink Auth Backend',
      registeredUsersCount: users.length,
      timestamp: new Date().toISOString()
    });
  }

  // Register endpoint
  if (pathname === '/api/auth/register' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', () => {
      try {
        const payload = JSON.parse(body || '{}');
        const { name, email, password, role, company, phone, linkedin, bio } = payload;

        if (!name || !email || !password) {
          return sendJson(res, 400, { error: 'Name, email, and password are required fields.' });
        }
        if (password.length < 4) {
          return sendJson(res, 400, { error: 'Password must be at least 4 characters long.' });
        }

        const cleanEmail = String(email).trim().toLowerCase();
        const normPhone = normalizePhone(phone);
        const users = readUsers();

        // Strict duplicate check across registered users
        const duplicate = users.find(u => 
          u.email.toLowerCase() === cleanEmail ||
          (normPhone && normalizePhone(u.phone) === normPhone)
        );

        if (duplicate) {
          return sendJson(res, 409, {
            error: 'An account with this email or phone number is already registered. Please sign in.'
          });
        }

        const salt = crypto.randomBytes(16).toString('hex');
        const passwordHash = hashPassword(password, salt);

        const newUser = {
          id: `usr-${Date.now()}-${Math.random().toString(36).substring(2, 7)}`,
          name: String(name).trim(),
          email: cleanEmail,
          salt,
          passwordHash,
          role: String(role || 'Attendee').trim(),
          company: String(company || '').trim(),
          phone: String(phone || '').trim(),
          linkedin: String(linkedin || '').trim(),
          bio: String(bio || '').trim(),
          createdAt: new Date().toISOString()
        };

        users.push(newUser);
        writeUsers(users);

        // Omit password hash and salt from response
        const { salt: _, passwordHash: __, ...safeUser } = newUser;

        return sendJson(res, 201, {
          success: true,
          message: 'Account registered successfully with zero duplicates.',
          user: safeUser
        });
      } catch (err) {
        return sendJson(res, 400, { error: 'Invalid JSON payload: ' + err.message });
      }
    });
    return;
  }

  // Login endpoint
  if (pathname === '/api/auth/login' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', () => {
      try {
        const payload = JSON.parse(body || '{}');
        const { email, password } = payload;

        if (!email || !password) {
          return sendJson(res, 400, { error: 'Email and password are required.' });
        }

        const cleanEmail = String(email).trim().toLowerCase();
        const users = readUsers();

        const user = users.find(u => u.email.toLowerCase() === cleanEmail);
        if (!user) {
          return sendJson(res, 401, { error: 'Account not found. Please register first.' });
        }

        const computedHash = hashPassword(password, user.salt);
        if (computedHash !== user.passwordHash) {
          return sendJson(res, 401, { error: 'Incorrect password. Please verify and try again.' });
        }

        const { salt: _, passwordHash: __, ...safeUser } = user;

        return sendJson(res, 200, {
          success: true,
          message: 'Authentication successful.',
          user: safeUser
        });
      } catch (err) {
        return sendJson(res, 400, { error: 'Invalid JSON payload: ' + err.message });
      }
    });
    return;
  }

  // AI Voice Note Parsing endpoint (Groq)
  if (pathname === '/api/ai/parse' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', async () => {
      try {
        const { transcript } = JSON.parse(body || '{}');
        if (!transcript || !String(transcript).trim()) {
          return sendJson(res, 400, { error: 'Transcript is required.' });
        }

        const prompt = `
Extract the following contact details from this spoken voice note transcript:
"${transcript}"

Return ONLY a valid JSON object with these exact keys (no markdown fences, no extra text):
{
  "name": "person's name or empty string",
  "designation": "their job title, role, or company/organization",
  "skills": "comma-separated technical skills, domain expertise, or interests",
  "description": "brief summary of what they are working on or what was discussed",
  "phone": "any phone number mentioned or empty string"
}
`.trim();

        const raw = await callGroq(prompt);
        const cleanJson = raw.replace(/```json/gi, '').replace(/```/g, '').trim();
        const parsed = JSON.parse(cleanJson);
        return sendJson(res, 200, {
          success: true,
          parsed: {
            name: parsed.name || '',
            designation: parsed.designation || '',
            skills: parsed.skills || '',
            description: parsed.description || transcript,
            phone: parsed.phone || ''
          }
        });
      } catch (err) {
        return sendJson(res, 502, { error: err.message || 'AI parsing failed.' });
      }
    });
    return;
  }

  // AI Semantic Search endpoint (Groq)
  if (pathname === '/api/ai/search' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', async () => {
      try {
        const { query, people } = JSON.parse(body || '{}');
        if (!query || !Array.isArray(people)) {
          return sendJson(res, 400, { error: 'Query and people array are required.' });
        }

        const contactsSummary = people.map((p) =>
          `- Name: ${p.name}, Role: ${p.designation}, Notes: ${p.description}, Skills: ${(p.tags || []).join(', ')}, Phone: ${p.contactNumber}, LinkedIn: ${p.linkedinUrl}`
        ).join('\n');

        const prompt = `
User Query: "${query}"

Contacts Met at Events:
${contactsSummary}

You are a personal networking assistant.
Analyze the query and find the best contact match(es) from the list based on conceptual understanding (for example, if user asks about "LLMs", match "AI Engineer", "Machine Learning", "NLP"; if searching "Dart", match "Flutter").

Write your response as a clear, natural, conversational paragraph (like a helpful assistant speaking to the user).
Rules:
- DO NOT use markdown stars (**), asterisks, bullet points, or emojis.
- Clearly state the person's name, their role/designation, why they match based on your saved notes, and their contact details (phone number and LinkedIn URL if available) woven naturally into the paragraph.
- If multiple people match, write one short paragraph per person separated by a blank line.
- If no contacts match, state: "I could not find anyone in your saved event contacts who matches that specific skill set. Try searching for a broader role or skill."
`.trim();

        const result = await callGroq(prompt);
        return sendJson(res, 200, { success: true, result });
      } catch (err) {
        return sendJson(res, 502, { error: err.message || 'AI search failed.' });
      }
    });
    return;
  }

  // AI Follow-Up Pitch endpoint (Groq)
  if (pathname === '/api/ai/pitch' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', async () => {
      try {
        const { person, eventName } = JSON.parse(body || '{}');
        if (!person || !person.name) {
          return sendJson(res, 400, { error: 'Person details are required.' });
        }

        const prompt = `
Write a short, friendly, professional 2-sentence re-engagement message to ${person.name} (${person.designation || 'Professional'}) whom I met at ${eventName || 'an event'}.
Context from our conversation: ${person.description || 'General networking'}
Their skills: ${(person.tags || []).join(', ')}

Keep it natural, personalized, and ready to send via WhatsApp or LinkedIn. Do not include subject lines, placeholders, or emojis.
`.trim();

        const pitch = await callGroq(prompt);
        return sendJson(res, 200, { success: true, pitch });
      } catch (err) {
        return sendJson(res, 502, { error: err.message || 'AI pitch generation failed.' });
      }
    });
    return;
  }

  // AI LinkedIn Storytelling Post endpoint (Groq)
  if (pathname === '/api/ai/linkedin-post' && req.method === 'POST') {
    let body = '';
    req.on('data', chunk => { body += chunk; });
    req.on('end', async () => {
      try {
        const { eventTitle, eventDate, eventLocation, eventDescription, people } = JSON.parse(body || '{}');
        if (!eventTitle) {
          return sendJson(res, 400, { error: 'Event title is required.' });
        }

        const peopleSummary = Array.isArray(people) && people.length > 0
          ? people.map((p) => `- ${p.name} (${p.designation || 'Attendee'})${p.description ? ': ' + p.description : ''}${p.linkedinUrl ? ' | LinkedIn: ' + p.linkedinUrl : ''}`).join('\n')
          : 'No specific contacts recorded yet.';

        const prompt = `
Write a genuine, human, storytelling-style LinkedIn post about attending "${eventTitle}"${eventLocation ? ` at ${eventLocation}` : ''}${eventDate ? ` on ${eventDate}` : ''}.
Event Description: ${eventDescription || 'An inspiring networking and tech event.'}

People I met at the event:
${peopleSummary}

Rules:
- Write like a real human sharing a thoughtful story, not like an AI or corporate press release.
- Highlight key takeaways and the value of the conversations you had.
- DO NOT use emojis or markdown stars (**).
- At the end of the post, add a short section titled "People to Tag:" listing each person's name, role, and LinkedIn URL (if provided) so the user can easily @mention them when posting on LinkedIn.
`.trim();

        const post = await callGroq(prompt);
        return sendJson(res, 200, { success: true, post });
      } catch (err) {
        return sendJson(res, 502, { error: err.message || 'AI LinkedIn post generation failed.' });
      }
    });
    return;
  }

  // Fallback 404
  sendJson(res, 404, { error: 'Endpoint not found.' });
});

server.listen(PORT, () => {
  console.log(`EventLink Auth Backend Server running on http://localhost:${PORT}`);
  console.log(`Persistent Database File: ${DB_FILE}`);
});
