import React from 'react';

const LANGUAGES = [
  { code: 'en', label: 'English', native: 'English', voiceCode: 'en-IN', icon: '🇬🇧' },
  { code: 'te', label: 'Telugu', native: 'తెలుగు', voiceCode: 'te-IN', icon: '🇮🇳' },
  { code: 'hi', label: 'Hindi', native: 'हिन्दी', voiceCode: 'hi-IN', icon: '🇮🇳' },
];

export default function LanguageSelectScreen({ onSelectLanguage }) {
  return (
    <div className="language-screen" id="language-select-screen">
      <div className="language-screen__logo">
        <div className="language-screen__bank-icon">🏦</div>
        <h1 className="language-screen__title">SBI Kiosk</h1>
        <p className="language-screen__subtitle">Select your language to begin</p>
      </div>

      <div className="language-screen__buttons">
        {LANGUAGES.map((lang) => (
          <button
            key={lang.code}
            className="language-btn"
            id={`lang-btn-${lang.code}`}
            onClick={() => onSelectLanguage(lang)}
          >
            <span className="language-btn__icon">{lang.icon}</span>
            <span className="language-btn__label">{lang.label}</span>
            <span className="language-btn__native">{lang.native}</span>
          </button>
        ))}
      </div>
    </div>
  );
}
