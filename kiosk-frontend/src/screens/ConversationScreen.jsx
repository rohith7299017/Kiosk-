import React, { useState, useEffect, useRef } from 'react';
import { startListening, stopListening, speak, stopSpeaking } from '../utils/VoiceIO';
import { startConversation, sendMessage, endSession } from '../utils/api';
import ListeningIndicator from '../components/ListeningIndicator';
import SpeakingIndicator from '../components/SpeakingIndicator';

const SERVICE_LABELS = {
  BALANCE_INQUIRY: 'Balance Inquiry',
  MINI_STATEMENT: 'Mini Statement',
  CHEQUE_BOOK_REQUEST: 'Cheque Book Request',
  KYC_UPDATE: 'KYC Update',
  LOAN_APPLICATION: 'Loan Application',
  FD_ENROLLMENT: 'FD Enrollment',
  RD_ENROLLMENT: 'RD Enrollment',
  NEW_CUSTOMER_REGISTRATION: 'New Customer Registration',
};

function TransactionTable({ transactions }) {
  if (!transactions || transactions.length === 0) return null;

  return (
    <div className="transaction-table-wrapper" id="transaction-table">
      <table className="transaction-table">
        <thead>
          <tr>
            <th>#</th>
            <th>Date</th>
            <th>Description</th>
            <th>Type</th>
            <th>Amount</th>
            <th>Balance</th>
          </tr>
        </thead>
        <tbody>
          {transactions.map((txn, index) => (
            <tr key={index} className="transaction-row">
              <td>{txn.number || index + 1}</td>
              <td>{txn.date}</td>
              <td>{txn.description}</td>
              <td>
                <span className={`txn-type txn-type--${(txn.type || '').toLowerCase()}`}>
                  {txn.type}
                </span>
              </td>
              <td className={`txn-amount ${txn.type === 'CREDIT' ? 'txn-amount--credit' : 'txn-amount--debit'}`}>
                {txn.amount_formatted || `₹${txn.amount}`}
              </td>
              <td>{txn.balance_after_formatted || `₹${txn.balance_after}`}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default function ConversationScreen({ serviceType, accountNumber, language, onGoBack }) {
  const [messages, setMessages] = useState([]);
  const [isListening, setIsListening] = useState(false);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [sessionId, setSessionId] = useState(null);
  const [flowComplete, setFlowComplete] = useState(false);
  const [status, setStatus] = useState('Starting...');
  const [displayData, setDisplayData] = useState(null);
  const messagesEndRef = useRef(null);
  const initialized = useRef(false);

  // Auto-scroll to bottom when messages change
  useEffect(() => {
    if (messagesEndRef.current) {
      messagesEndRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, displayData]);

  // Initialize conversation session
  useEffect(() => {
    if (initialized.current) return;
    initialized.current = true;

    initSession();

    return () => {
      stopListening();
      stopSpeaking();
    };
  }, []);

  const initSession = async () => {
    try {
      const result = await startConversation(accountNumber, serviceType);
      setSessionId(result.sessionId);

      const greeting = result.greeting;
      addAssistantMessage(greeting);

      setIsSpeaking(true);
      setStatus('');
      speak(greeting, language.voiceCode, () => {
        setIsSpeaking(false);
        if (!flowComplete) {
          beginListening();
        }
      });
    } catch (err) {
      setStatus('Unable to start conversation. Please go back and try again.');
    }
  };

  const addAssistantMessage = (text) => {
    setMessages((prev) => [...prev, { role: 'assistant', text }]);
  };

  const addUserMessage = (text) => {
    setMessages((prev) => [...prev, { role: 'user', text }]);
  };

  const beginListening = () => {
    setIsListening(true);
    setStatus('');

    startListening(
      async (transcript) => {
        setIsListening(false);
        addUserMessage(transcript);
        setStatus('Processing...');

        try {
          const result = await sendMessage(sessionId, transcript, serviceType);
          const responseText = result.responseText;
          const isComplete = result.flowComplete;

          addAssistantMessage(responseText);
          setFlowComplete(isComplete);

          // If backend returned transaction display data, show it
          if (result.displayData && result.displayData.length > 0) {
            setDisplayData(result.displayData);
          }

          setIsSpeaking(true);
          setStatus('');
          speak(responseText, language.voiceCode, () => {
            setIsSpeaking(false);
            if (!isComplete) {
              beginListening();
            } else {
              setStatus('Flow complete. You can go back to the home screen.');
            }
          });
        } catch (err) {
          const errorMsg = 'Sorry, there was a problem processing your request. Please try again.';
          addAssistantMessage(errorMsg);
          speak(errorMsg, language.voiceCode, () => {
            beginListening();
          });
        }
      },
      (err) => {
        setIsListening(false);
        // Silently retry on speech recognition errors
        setTimeout(() => {
          if (!flowComplete) {
            beginListening();
          }
        }, 1500);
      },
      language.voiceCode
    );
  };

  const handleGoBack = async () => {
    stopListening();
    stopSpeaking();

    if (sessionId) {
      try {
        await endSession(sessionId);
      } catch (err) {
        // Best effort
      }
    }

    onGoBack();
  };

  return (
    <div className="conversation-screen" id="conversation-screen">
      <header className="conversation-screen__header">
        <button
          className="conversation-screen__back-btn"
          id="conversation-back-btn"
          onClick={handleGoBack}
        >
          ← Go Back
        </button>
        <span className="conversation-screen__service-name">
          {SERVICE_LABELS[serviceType] || serviceType}
        </span>
      </header>

      <div className="conversation-screen__messages" id="conversation-messages">
        {messages.map((msg, index) => (
          <div
            key={index}
            className={`chat-bubble chat-bubble--${msg.role}`}
          >
            {msg.text}
          </div>
        ))}

        {displayData && <TransactionTable transactions={displayData} />}

        <div ref={messagesEndRef} />
      </div>

      <div className="conversation-screen__status-bar">
        {isSpeaking && <SpeakingIndicator />}
        {isListening && <ListeningIndicator />}
        {!isSpeaking && !isListening && status && (
          <span className="conversation-screen__status-text">{status}</span>
        )}
      </div>
    </div>
  );
}
