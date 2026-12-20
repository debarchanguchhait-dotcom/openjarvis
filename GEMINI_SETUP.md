# OpenJarvis + Gemini

This repository is set up to import the official [Stanford OpenJarvis](https://github.com/open-jarvis/OpenJarvis) source and prepare a Gemini-backed cloud deployment.

## One-time source import
Open the **Actions** tab, select **Import Stanford OpenJarvis**, and tap **Run workflow**. The workflow copies the official upstream source into this repository and adds the Render Blueprint and Gemini setup notes.

## Deploy to cloud
After the workflow completes, open [Render Blueprint](https://dashboard.render.com/blueprint/new?repo=https://github.com/debarchanguchhait-dotcom/openjarvis) and follow the prompts. Supply your Gemini API key as the secret `GOOGLE_API_KEY` when requested. Never commit API keys.

See [GEMINI_SETUP.md](GEMINI_SETUP.md) after import for deployment notes.
