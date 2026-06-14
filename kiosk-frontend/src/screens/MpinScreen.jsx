import React, { useState } from 'react';
import { verifyMpin } from '../utils/api';
import { speak } from '../utils/VoiceIO';

const MAX_MPIN_LENGTH = 4;

export default function MpinScreen({ customerName, accountNumber, language, onMpinVerified }) {
  const [mpin, setMpin] = useState('');
  const [error, setError] = useState('');
  const [isVerifying, setIsVerifying] = useState(false);

  const handleDigitPress = (digit) => {
    if (mpin.length < MAX_MPIN_LENGTH) {
      setMpin((prev) => prev + digit);
      setError('');
    }
  };

  const handleBackspace = () => {
    setMpin((prev) => prev.slice(0, -1));
    setError('');
  };

  const handleConfirm = async () => {
    if (mpin.length !== MAX_MPIN_LENGTH) {
      setError('Please enter a 4-digit MPIN.');
      return;
    }

    setIsVerifying(true);
    setError('');

    try {
      const result = await verifyMpin(accountNumber, mpin);

      if (result.success) {
        onMpinVerified();
      } else {
        setMpin('');
        setError(result.message);
        speak(result.message, language.voiceCode);

        if (result.locked) {
          // Account is locked — stay on this screen, user sees the error
        }
      }
    } catch (err) {
      setMpin('');
      setError('Unable to connect to the server. Please try again.');
    } finally {
      setIsVerifying(false);
    }
  };

  const getGreeting = () => {
    switch (language.code) {
      case 'te': return `నమస్కారం, ${customerName}. దయచేసి మీ MPIN నమోదు చేయండి.`;
      case 'hi': return `नमस्ते, ${customerName}. कृपया अपना MPIN दर्ज करें।`;
      default: return `Welcome back, ${customerName}. Please enter your MPIN.`;
    }
  };

  return (
    <div className="mpin-screen" id="mpin-screen">
      <h1 className="mpin-screen__greeting">{getGreeting()}</h1>
      <p className="mpin-screen__prompt">Enter 4-digit MPIN</p>

      {/* MPIN dots */}
      <div className="mpin-screen__dots" id="mpin-dots">
        {Array.from({ length: MAX_MPIN_LENGTH }).map((_, i) => (
          <div
            key={i}
            className={`mpin-dot ${i < mpin.length ? 'mpin-dot--filled' : ''}`}
          />
        ))}
      </div>

      {/* Error message */}
      <p className="mpin-screen__error">{error}</p>

      {/* Keypad */}
      <div className="mpin-screen__keypad" id="mpin-keypad">
        {[1, 2, 3, 4, 5, 6, 7, 8, 9].map((digit) => (
          <button
            key={digit}
            className="keypad-btn"
            id={`keypad-${digit}`}
            onClick={() => handleDigitPress(String(digit))}
            disabled={isVerifying}
          >
            {digit}
          </button>
        ))}
        <button
          className="keypad-btn keypad-btn--action"
          id="keypad-backspace"
          onClick={handleBackspace}
          disabled={isVerifying}
        >
          ⌫
        </button>
        <button
          className="keypad-btn"
          id="keypad-0"
          onClick={() => handleDigitPress('0')}
          disabled={isVerifying}
        >
          0
        </button>
        <button
          className="keypad-btn keypad-btn--confirm"
          id="keypad-confirm"
          onClick={handleConfirm}
          disabled={isVerifying || mpin.length !== MAX_MPIN_LENGTH}
        >
          {isVerifying ? '...' : '✓'}
        </button>
      </div>
    </div>
  );
}
