import React from 'react';

export default function SpeakingIndicator() {
  return (
    <div className="speaking-indicator" id="speaking-indicator">
      <div className="speaking-indicator__bars">
        <div className="speaking-indicator__bar"></div>
        <div className="speaking-indicator__bar"></div>
        <div className="speaking-indicator__bar"></div>
        <div className="speaking-indicator__bar"></div>
        <div className="speaking-indicator__bar"></div>
        <div className="speaking-indicator__bar"></div>
        <div className="speaking-indicator__bar"></div>
      </div>
      <span className="speaking-indicator__label">Speaking...</span>
    </div>
  );
}
