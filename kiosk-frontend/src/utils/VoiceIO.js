/**
 * VoiceIO.js — Voice input/output utility using Web Speech API
 *
 * Provides named exports for starting/stopping speech recognition
 * and text-to-speech synthesis. Language codes: en-IN, te-IN, hi-IN.
 */

let recognitionInstance = null;
let silenceTimer = null;

/**
 * Start listening for speech input using the Web Speech API.
 * @param {function} onResult - Called with the final recognized text string
 * @param {function} onError - Called with error info if recognition fails
 * @param {string} language - BCP-47 language code (default: 'en-IN')
 * @param {function} onInterim - Called with interim (partial) text as the user speaks
 * @param {object} options - { continuous: false, silenceTimeoutMs: 2500 }
 */
export function startListening(onResult, onError, language = 'en-IN', onInterim = null, options = {}) {
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;

  if (!SpeechRecognition) {
    if (onError) {
      onError({ error: 'not-supported', message: 'Speech recognition is not supported in this browser.' });
    }
    return;
  }

  stopListening();

  const continuous = options.continuous || false;
  const silenceTimeoutMs = options.silenceTimeoutMs || 2500;

  recognitionInstance = new SpeechRecognition();
  recognitionInstance.lang = language;
  recognitionInstance.interimResults = true;
  recognitionInstance.maxAlternatives = 1;
  recognitionInstance.continuous = continuous;

  let fullTranscript = '';
  let hasReceivedResult = false;

  const resetSilenceTimer = () => {
    if (silenceTimer) {
      clearTimeout(silenceTimer);
      silenceTimer = null;
    }
  };

  const startSilenceTimer = () => {
    resetSilenceTimer();
    if (continuous && hasReceivedResult) {
      silenceTimer = setTimeout(() => {
        // User stopped talking — finalize
        if (recognitionInstance) {
          recognitionInstance.onend = () => {
            recognitionInstance = null;
            if (onResult && fullTranscript.trim()) {
              onResult(fullTranscript.trim());
            }
          };
          try {
            recognitionInstance.stop();
          } catch (e) {
            // ignore
          }
        }
      }, silenceTimeoutMs);
    }
  };

  recognitionInstance.onresult = (event) => {
    hasReceivedResult = true;

    // Build full transcript from all results
    let interim = '';
    let final = '';
    for (let i = 0; i < event.results.length; i++) {
      const result = event.results[i];
      if (result.isFinal) {
        final += result[0].transcript + ' ';
      } else {
        interim += result[0].transcript;
      }
    }

    fullTranscript = (final + interim).trim();

    if (continuous) {
      // In continuous mode, show interim and reset silence timer
      if (onInterim) {
        onInterim(fullTranscript);
      }
      startSilenceTimer();
    } else {
      // In non-continuous mode, behave as before
      const lastResult = event.results[event.results.length - 1];
      if (lastResult.isFinal) {
        if (onResult) {
          onResult(lastResult[0].transcript);
        }
      } else {
        if (onInterim) {
          onInterim(lastResult[0].transcript);
        }
      }
    }
  };

  recognitionInstance.onerror = (event) => {
    resetSilenceTimer();
    if (event.error === 'aborted') {
      return;
    }
    if (onError) {
      onError({ error: event.error, message: `Speech recognition error: ${event.error}` });
    }
  };

  recognitionInstance.onend = () => {
    resetSilenceTimer();
    // In continuous mode, if the browser auto-stops (e.g. no speech detected),
    // deliver whatever we have
    if (continuous && hasReceivedResult && fullTranscript.trim()) {
      recognitionInstance = null;
      if (onResult) {
        onResult(fullTranscript.trim());
      }
      return;
    }
    recognitionInstance = null;
  };

  try {
    recognitionInstance.start();
  } catch (e) {
    if (onError) {
      onError({ error: 'start-failed', message: e.message });
    }
  }
}

/**
 * Stop any active speech recognition.
 */
export function stopListening() {
  if (silenceTimer) {
    clearTimeout(silenceTimer);
    silenceTimer = null;
  }
  if (recognitionInstance) {
    try {
      recognitionInstance.abort();
    } catch (e) {
      // Ignore errors when stopping
    }
    recognitionInstance = null;
  }
}

/**
 * Speak text aloud using the Web Speech API SpeechSynthesis.
 * @param {string} text - The text to speak
 * @param {string} language - BCP-47 language code (default: 'en-IN')
 * @param {function} onEnd - Called when speech finishes
 */
export function speak(text, language = 'en-IN', onEnd = null) {
  stopSpeaking();

  if (!window.speechSynthesis) {
    console.warn('Speech synthesis not supported.');
    if (onEnd) onEnd();
    return;
  }

  const utterance = new SpeechSynthesisUtterance(text);
  utterance.lang = language;
  utterance.rate = 0.9;
  utterance.pitch = 1.0;
  utterance.volume = 1.0;

  // Try to find a voice matching the language
  const voices = window.speechSynthesis.getVoices();
  const matchingVoice = voices.find(v => v.lang.startsWith(language.split('-')[0]));
  if (matchingVoice) {
    utterance.voice = matchingVoice;
  }

  utterance.onend = () => {
    if (onEnd) onEnd();
  };

  utterance.onerror = (event) => {
    console.error('Speech synthesis error:', event.error);
    if (onEnd) onEnd();
  };

  window.speechSynthesis.speak(utterance);
}

/**
 * Stop any active speech synthesis.
 */
export function stopSpeaking() {
  if (window.speechSynthesis) {
    window.speechSynthesis.cancel();
  }
}
