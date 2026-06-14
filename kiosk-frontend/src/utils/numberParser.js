/**
 * numberParser.js — Converts spoken number words in multiple languages to digit strings.
 *
 * Handles:
 * - English number words (zero, one, two, ... nine)
 * - Telugu number words (సున్నా, ఒకటి, రెండు, ... తొమ్మిది)
 * - Hindi number words (शून्य, एक, दो, ... नौ)
 * - Native script digits (Telugu ౦-౯, Hindi ०-९)
 * - Plain ASCII digits (0-9)
 */

const ENGLISH_WORDS = {
  'zero': '0', 'oh': '0', 'o': '0',
  'one': '1', 'won': '1',
  'two': '2', 'to': '2', 'too': '2',
  'three': '3', 'tree': '3',
  'four': '4', 'for': '4', 'fore': '4',
  'five': '5',
  'six': '6',
  'seven': '7',
  'eight': '8', 'ate': '8',
  'nine': '9',
  'double': 'DOUBLE', 'triple': 'TRIPLE',
};

const TELUGU_WORDS = {
  'సున్నా': '0', 'సున్న': '0', 'జీరో': '0',
  'ఒకటి': '1', 'ఒక': '1', 'వన్': '1',
  'రెండు': '2', 'రెండ': '2', 'టూ': '2',
  'మూడు': '3', 'మూడ': '3', 'త్రీ': '3',
  'నాలుగు': '4', 'నాలుగ': '4', 'ఫోర్': '4',
  'ఐదు': '5', 'అయిదు': '5', 'ఫైవ్': '5',
  'ఆరు': '6', 'సిక్స్': '6',
  'ఏడు': '7', 'సెవెన్': '7',
  'ఎనిమిది': '8', 'ఎనమది': '8', 'ఏట్': '8',
  'తొమ్మిది': '9', 'నైన్': '9',
  'డబల్': 'DOUBLE', 'ట్రిపుల్': 'TRIPLE',
};

const HINDI_WORDS = {
  'शून्य': '0', 'जीरो': '0', 'सुन्ना': '0',
  'एक': '1', 'वन': '1',
  'दो': '2', 'टू': '2',
  'तीन': '3', 'थ्री': '3',
  'चार': '4', 'फोर': '4',
  'पांच': '5', 'पाँच': '5', 'फाइव': '5',
  'छह': '6', 'छे': '6', 'सिक्स': '6',
  'सात': '7', 'सेवन': '7',
  'आठ': '8', 'एट': '8',
  'नौ': '9', 'नाइन': '9',
  'डबल': 'DOUBLE', 'ट्रिपल': 'TRIPLE',
};

// Native script digit characters → ASCII digits
const NATIVE_DIGIT_MAP = {
  // Telugu digits
  '౦': '0', '౧': '1', '౨': '2', '౩': '3', '౪': '4',
  '౫': '5', '౬': '6', '౭': '7', '౮': '8', '౯': '9',
  // Hindi/Devanagari digits
  '०': '0', '१': '1', '२': '2', '३': '3', '४': '4',
  '५': '5', '६': '6', '७': '7', '८': '8', '९': '9',
};

/**
 * Extract digits from spoken text in any supported language.
 * @param {string} text - The raw transcript from speech recognition
 * @param {string} langCode - Language code: 'en', 'te', or 'hi'
 * @returns {string} A string of digits extracted from the text
 */
export function extractDigits(text, langCode = 'en') {
  if (!text) return '';

  // Step 1: Replace native script digits with ASCII digits
  let processed = text;
  for (const [native, ascii] of Object.entries(NATIVE_DIGIT_MAP)) {
    processed = processed.replaceAll(native, ascii);
  }

  // Step 2: Pick the right word map based on language
  let wordMap;
  switch (langCode) {
    case 'te':
      wordMap = { ...TELUGU_WORDS, ...ENGLISH_WORDS };
      break;
    case 'hi':
      wordMap = { ...HINDI_WORDS, ...ENGLISH_WORDS };
      break;
    default:
      wordMap = ENGLISH_WORDS;
      break;
  }

  // Step 3: Tokenize and convert word-by-word
  const tokens = processed.split(/[\s,.\-]+/).filter(Boolean);
  let digits = '';
  let pendingMultiplier = null; // for "double" / "triple"

  for (const token of tokens) {
    const lower = token.toLowerCase();

    // Check if it's already a plain digit
    if (/^\d+$/.test(token)) {
      if (pendingMultiplier) {
        digits += token.repeat(pendingMultiplier === 'DOUBLE' ? 2 : 3);
        pendingMultiplier = null;
      } else {
        digits += token;
      }
      continue;
    }

    // Look up in word map
    const mapped = wordMap[lower] || wordMap[token];
    if (mapped === 'DOUBLE') {
      pendingMultiplier = 'DOUBLE';
      continue;
    }
    if (mapped === 'TRIPLE') {
      pendingMultiplier = 'TRIPLE';
      continue;
    }
    if (mapped) {
      if (pendingMultiplier) {
        digits += mapped.repeat(pendingMultiplier === 'DOUBLE' ? 2 : 3);
        pendingMultiplier = null;
      } else {
        digits += mapped;
      }
      continue;
    }

    // Try partial matching — the token might contain a digit character
    for (const char of token) {
      if (/\d/.test(char)) {
        digits += char;
      }
    }

    // Clear pending multiplier if the next word wasn't a digit
    pendingMultiplier = null;
  }

  return digits;
}
