# OpenJarvis + Gemini cloud setup

This repository imports the official OpenJarvis source from https://github.com/open-jarvis/OpenJarvis.

## Deploy
1. In Render, choose **New > Blueprint** and connect this GitHub repository.
2. Render reads render.yaml. Provide your Gemini API key as GOOGLE_API_KEY in Render's secret field. Never commit the key or put it in chat.
3. Deploy. The service uses the Google engine and gemini-2.5-flash; its API endpoint is protected by the generated OPENJARVIS_API_KEY.

## Important
- The free Render web service may sleep when idle and its filesystem is ephemeral; it is not guaranteed to be always-on and local memory/state may not persist across restarts.
- Gemini API usage may incur charges or have quota limits depending on the Google AI account and model availability.
- Keep OPENJARVIS_API_KEY private too. Do not expose it in a public frontend.
- This deploy is a server/API, not a phone-call app by itself.
- Source project and documentation: https://github.com/open-jarvis/OpenJarvis and https://open-jarvis.github.io/OpenJarvis/
