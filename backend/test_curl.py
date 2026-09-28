import requests
import os

api_key = os.getenv("GEMINI_API_KEY", "YOUR_API_KEY")
url = f"https://generativelanguage.googleapis.com/v1beta/models?key={api_key}"
models = []
while url:
    response = requests.get(url).json()
    for model in response.get("models", []):
        if "generateContent" in model.get("supportedGenerationMethods", []):
            models.append(model["name"])
    
    if "nextPageToken" in response:
        url = f"https://generativelanguage.googleapis.com/v1beta/models?key={api_key}&pageToken={response['nextPageToken']}"
    else:
        url = None

print("Available models for generateContent:")
for m in models:
    print(m)
