import { ParsedContact, Person } from '../types';
import { parseLocally } from './localContactParser';
import { searchLocally } from './localSemanticSearch';

const STORAGE_KEY_AI_KEY = 'eventlink_gemini_api_key';

export function getApiKey(): string {
  // Never bundle server API keys into the client JS for Play Store security.
  // Only return a user-entered custom key from localStorage if present.
  const custom = localStorage.getItem(STORAGE_KEY_AI_KEY);
  if (custom && custom.trim().length > 0) return custom.trim();
  return '';
}

export function saveApiKey(key: string): void {
  localStorage.setItem(STORAGE_KEY_AI_KEY, key.trim());
}

/**
 * Parses a spoken voice transcript into structured contact fields.
 * Routes through the backend Groq proxy first (keeping API keys off the client),
 * with an instant local fallback if the backend is offline.
 */
export async function parseVoiceTranscript(transcript: string): Promise<ParsedContact> {
  if (import.meta.env?.MODE !== 'test') {
    try {
      const res = await fetch('/api/ai/parse', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ transcript })
      });
      if (res.ok) {
        const data = await res.json();
        if (data?.parsed) {
          return {
            name: data.parsed.name || '',
            designation: data.parsed.designation || '',
            skills: data.parsed.skills || '',
            description: data.parsed.description || transcript,
            phone: data.parsed.phone || ''
          };
        }
      }
    } catch (err) {
      console.warn('Backend Groq voice parsing unavailable, using local parser:', err);
    }
  }

  return parseLocally(transcript);
}

/**
 * Searches through contacts using Groq on the backend to find people matching conceptual queries.
 * Falls back to local semantic reasoning if the backend is offline.
 */
export async function searchContacts(query: string, people: Person[]): Promise<string> {
  if (import.meta.env?.MODE !== 'test' && people.length > 0) {
    try {
      const res = await fetch('/api/ai/search', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ query, people })
      });
      if (res.ok) {
        const data = await res.json();
        if (data?.result && data.result.trim().length > 0) {
          return data.result;
        }
      }
    } catch (err) {
      console.warn('Backend Groq search unavailable, falling back to local semantic search:', err);
    }
  }

  return searchLocally(query, people);
}

/**
 * Generates an automated, personalized follow-up message for dormant outbound contacts.
 */
export async function generateFollowUpMessage(person: Person, eventTitle: string): Promise<string> {
  if (import.meta.env?.MODE !== 'test') {
    try {
      const res = await fetch('/api/ai/pitch', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ person, eventName: eventTitle })
      });
      if (res.ok) {
        const data = await res.json();
        if (data?.pitch && data.pitch.trim().length > 0) {
          return data.pitch.trim().replace(/^["']|["']$/g, '');
        }
      }
    } catch {
      // Fall back to deterministic template
    }
  }

  return `Hi ${person.name}, it was great meeting you at ${eventTitle}. Would love to stay connected and follow up on our conversation regarding ${person.designation || 'our projects'}.`;
}
