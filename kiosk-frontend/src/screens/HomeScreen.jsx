import React from 'react';

const SERVICES = [
  { type: 'BALANCE_INQUIRY', label: 'Balance Inquiry', icon: '💰' },
  { type: 'MINI_STATEMENT', label: 'Mini Statement', icon: '📋' },
  { type: 'CHEQUE_BOOK_REQUEST', label: 'Cheque Book Request', icon: '📒' },
  { type: 'KYC_UPDATE', label: 'KYC Update', icon: '🪪' },
  { type: 'LOAN_APPLICATION', label: 'Loan Application', icon: '🏠' },
  { type: 'FD_ENROLLMENT', label: 'FD Enrollment', icon: '🏦' },
  { type: 'RD_ENROLLMENT', label: 'RD Enrollment', icon: '📈' },
  { type: 'NEW_CUSTOMER_REGISTRATION', label: 'New Customer', icon: '👤' },
];

export default function HomeScreen({ customerName, accountNumber, language, onSelectService, onLogout }) {
  const getTitle = () => {
    switch (language.code) {
      case 'te': return 'మీకు ఏ సేవ కావాలి?';
      case 'hi': return 'आपको किस सेवा की आवश्यकता है?';
      default: return 'How can we help you today?';
    }
  };

  return (
    <div className="home-screen" id="home-screen">
      <header className="home-screen__header">
        <div className="home-screen__user-info">
          <span className="home-screen__name">{customerName}</span>
          <span className="home-screen__account">A/C: {accountNumber}</span>
        </div>
        <button
          className="home-screen__logout-btn"
          id="logout-btn"
          onClick={onLogout}
        >
          Logout
        </button>
      </header>

      <main className="home-screen__content">
        <h2 className="home-screen__title">{getTitle()}</h2>

        <div className="home-screen__grid">
          {SERVICES.map((service) => (
            <button
              key={service.type}
              className="service-btn"
              id={`service-${service.type.toLowerCase()}`}
              onClick={() => onSelectService(service.type)}
            >
              <span className="service-btn__icon">{service.icon}</span>
              <span className="service-btn__label">{service.label}</span>
            </button>
          ))}
        </div>
      </main>
    </div>
  );
}
