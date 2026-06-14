import React, { useEffect, useState, useRef } from 'react';
import { startListening, stopListening, speak, stopSpeaking } from '../utils/VoiceIO';
import { verifyAccount } from '../utils/api';
import { extractDigits } from '../utils/numberParser';
import ListeningIndicator from '../components/ListeningIndicator';
import SpeakingIndicator from '../components/SpeakingIndicator';

export default function WelcomeScreen({ language, onAccountVerified, onBack }) {
  const [isListening, setIsListening] = useState(false);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [error, setError] = useState('');
  const [status, setStatus] = useState('');
  const [spokenText, setSpokenText] = useState('');
  const hasGreeted = useRef(false);

  const getGreeting = () => {
    switch (language.code) {
      case 'te': return 'SBI కి స్వాగతం. దయచేసి మీ ఖాతా నంబర్ చెప్పండి.';
      case 'hi': return 'SBI में आपका स्वागत है। कृपया अपना खाता नंबर बोलें।';
      default: return 'Welcome to SBI. Please say your account number.';
    }
  };

  useEffect(() => {
    if (hasGreeted.current) return;
    hasGreeted.current = true;

    setIsSpeaking(true);
    speak(getGreeting(), language.voiceCode, () => {
      setIsSpeaking(false);
      beginListening();
    });

    return () => {
      stopListening();
      stopSpeaking();
    };
  }, []);

  const beginListening = () => {
    setError('');
    setSpokenText('');
    setIsListening(true);
    setStatus('Listening for your account number...');

    startListening(
      async (transcript) => {
        setIsListening(false);
        setSpokenText(transcript);
        setStatus('Verifying account...');

        // Extract digits from spoken text (handles Telugu, Hindi, English number words)
        const digits = extractDigits(transcript, language.code);

        if (!digits || digits.length < 5) {
          setError('Could not recognize an account number. Please try again.');
          setTimeout(() => beginListening(), 2000);
          return;
        }

        try {
          const result = await verifyAccount(digits);

          if (result.success) {
            onAccountVerified({
              accountNumber: result.accountNumber,
              customerName: result.customerName,
            });
          } else {
            setError(result.message || 'Account not found. Please try again.');
            speak(result.message || 'Account not found. Please try again.', language.voiceCode, () => {
              setTimeout(() => beginListening(), 1000);
            });
          }
        } catch (err) {
          setError('Unable to connect to the server. Please try again.');
          setTimeout(() => beginListening(), 3000);
        }
      },
      (err) => {
        setIsListening(false);
        setError(err.message || 'Voice recognition failed. Please try again.');
        setTimeout(() => beginListening(), 2000);
      },
      language.voiceCode,
      (interimText) => {
        setSpokenText(interimText);
      },
      { continuous: true, silenceTimeoutMs: 2500 }
    );
  };

  return (
    <div className="welcome-screen" id="welcome-screen">
      <h1 className="welcome-screen__message">{getGreeting()}</h1>

      {isSpeaking && <SpeakingIndicator />}
      {isListening && <ListeningIndicator />}

      {spokenText && (
        <div className="welcome-screen__transcript" id="spoken-account-number">
          <span className="welcome-screen__transcript-label">You said:</span>
          <span className="welcome-screen__transcript-text">{spokenText}</span>
          {extractDigits(spokenText, language.code) && (
            <span className="welcome-screen__transcript-digits">
              Account: {extractDigits(spokenText, language.code)}
            </span>
          )}
        </div>
      )}

      {status && !error && !spokenText && (
        <p className="welcome-screen__status">{status}</p>
      )}

      {error && (
        <div>
          <p className="welcome-screen__error">{error}</p>
          <button
            className="welcome-screen__retry-btn"
            id="welcome-retry-btn"
            onClick={beginListening}
            style={{ marginTop: '1rem' }}
          >
            🎙️ Try Again
          </button>
        </div>
      )}
    </div>
  );
}
