import React, { useState, useCallback } from 'react';
import LanguageSelectScreen from './LanguageSelectScreen';
import WelcomeScreen from './WelcomeScreen';
import MpinScreen from './MpinScreen';
import HomeScreen from './HomeScreen';
import ConversationScreen from './ConversationScreen';
import { stopListening, stopSpeaking } from '../utils/VoiceIO';

const SCREENS = {
  LANGUAGE_SELECT: 'LANGUAGE_SELECT',
  WELCOME: 'WELCOME',
  MPIN: 'MPIN',
  HOME: 'HOME',
  CONVERSATION: 'CONVERSATION',
};

export default function KioskShell() {
  const [currentScreen, setCurrentScreen] = useState(SCREENS.LANGUAGE_SELECT);
  const [language, setLanguage] = useState(null);
  const [sessionUser, setSessionUser] = useState(null);
  const [activeService, setActiveService] = useState(null);

  const handleSelectLanguage = useCallback((lang) => {
    setLanguage(lang);
    setCurrentScreen(SCREENS.WELCOME);
  }, []);

  const handleAccountVerified = useCallback((userInfo) => {
    setSessionUser(userInfo);
    setCurrentScreen(SCREENS.MPIN);
  }, []);

  const handleMpinVerified = useCallback(() => {
    setCurrentScreen(SCREENS.HOME);
  }, []);

  const handleSelectService = useCallback((serviceType) => {
    setActiveService(serviceType);
    setCurrentScreen(SCREENS.CONVERSATION);
  }, []);

  const handleConversationGoBack = useCallback(() => {
    setActiveService(null);
    setCurrentScreen(SCREENS.HOME);
  }, []);

  const handleLogout = useCallback(() => {
    stopListening();
    stopSpeaking();
    setSessionUser(null);
    setActiveService(null);
    setLanguage(null);
    setCurrentScreen(SCREENS.LANGUAGE_SELECT);
  }, []);

  const renderScreen = () => {
    switch (currentScreen) {
      case SCREENS.LANGUAGE_SELECT:
        return (
          <LanguageSelectScreen onSelectLanguage={handleSelectLanguage} />
        );

      case SCREENS.WELCOME:
        return (
          <WelcomeScreen
            language={language}
            onAccountVerified={handleAccountVerified}
            onBack={() => setCurrentScreen(SCREENS.LANGUAGE_SELECT)}
          />
        );

      case SCREENS.MPIN:
        return (
          <MpinScreen
            customerName={sessionUser?.customerName || ''}
            accountNumber={sessionUser?.accountNumber || ''}
            language={language}
            onMpinVerified={handleMpinVerified}
          />
        );

      case SCREENS.HOME:
        return (
          <HomeScreen
            customerName={sessionUser?.customerName || ''}
            accountNumber={sessionUser?.accountNumber || ''}
            language={language}
            onSelectService={handleSelectService}
            onLogout={handleLogout}
          />
        );

      case SCREENS.CONVERSATION:
        return (
          <ConversationScreen
            serviceType={activeService}
            accountNumber={sessionUser?.accountNumber || ''}
            language={language}
            onGoBack={handleConversationGoBack}
          />
        );

      default:
        return <LanguageSelectScreen onSelectLanguage={handleSelectLanguage} />;
    }
  };

  return (
    <div className="kiosk-shell" id="kiosk-shell">
      {renderScreen()}
    </div>
  );
}
