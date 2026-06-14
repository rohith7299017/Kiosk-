/**
 * api.js — All fetch calls to the Spring Boot backend.
 * Base URL: http://localhost:8080/api
 */

const BASE_URL = 'http://localhost:8080/api';

/**
 * Verify an account number exists and get customer info.
 * @param {string} accountNumber
 * @returns {Promise<{success: boolean, customerName: string, accountNumber: string, message: string}>}
 */
export async function verifyAccount(accountNumber) {
  const response = await fetch(`${BASE_URL}/auth/verify-account`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ accountNumber }),
  });

  if (!response.ok) {
    throw new Error(`Server error: ${response.status}`);
  }

  return response.json();
}

/**
 * Verify the MPIN for a given account.
 * @param {string} accountNumber
 * @param {string} mpin
 * @returns {Promise<{success: boolean, message: string, locked: boolean, remainingAttempts: number}>}
 */
export async function verifyMpin(accountNumber, mpin) {
  const response = await fetch(`${BASE_URL}/auth/verify-mpin`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ accountNumber, mpin }),
  });

  if (!response.ok) {
    throw new Error(`Server error: ${response.status}`);
  }

  return response.json();
}

/**
 * Start a new conversation session for a given service type.
 * @param {string} accountNumber
 * @param {string} serviceType
 * @returns {Promise<{sessionId: string, greeting: string}>}
 */
export async function startConversation(accountNumber, serviceType) {
  const response = await fetch(`${BASE_URL}/conversation/start`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ accountNumber, serviceType }),
  });

  if (!response.ok) {
    throw new Error(`Server error: ${response.status}`);
  }

  return response.json();
}

/**
 * Send a user message within an existing conversation session.
 * @param {string} sessionId
 * @param {string} userText
 * @param {string} serviceType
 * @returns {Promise<{responseText: string, flowComplete: boolean}>}
 */
export async function sendMessage(sessionId, userText, serviceType) {
  const response = await fetch(`${BASE_URL}/conversation/message`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ sessionId, userText, serviceType }),
  });

  if (!response.ok) {
    throw new Error(`Server error: ${response.status}`);
  }

  return response.json();
}

/**
 * End a conversation session.
 * @param {string} sessionId
 * @returns {Promise<{status: string, message: string}>}
 */
export async function endSession(sessionId) {
  const response = await fetch(`${BASE_URL}/conversation/end`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ sessionId }),
  });

  if (!response.ok) {
    throw new Error(`Server error: ${response.status}`);
  }

  return response.json();
}
