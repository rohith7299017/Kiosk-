import React from 'react';

export default function ListeningIndicator() {
  return (
    <div className="listening-indicator" id="listening-indicator">
      <div className="listening-indicator__rings">
        <div className="listening-indicator__core">🎙️</div>
        <div className="listening-indicator__ring"></div>
        <div className="listening-indicator__ring"></div>
        <div className="listening-indicator__ring"></div>
      </div>
      <span className="listening-indicator__label">Listening...</span>
    </div>
  );
}
