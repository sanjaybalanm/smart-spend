import os
from dotenv import load_dotenv
load_dotenv()
import google.generativeai as genai

GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")
print(f"API Key found: {bool(GEMINI_API_KEY)}")

genai.configure(api_key=GEMINI_API_KEY)
model = genai.GenerativeModel('gemini-pro')

try:
    print("Calling Gemini...")
    response = model.generate_content("Say 'hello' in JSON format like {\"greeting\": \"hello\"}")
    print("Response:", response.text)
except Exception as e:
    print("Error:", e)
