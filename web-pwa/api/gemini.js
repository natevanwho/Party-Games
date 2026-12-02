// Optional Serverless Proxy for Vercel / Cloudflare / Netlify Functions.
// Set GEMINI_API_KEY in your hosting environment variables to allow AI pack
// generation without requiring users to enter an API key in the browser.

export default async function handler(req, res) {
  if (req.method !== "POST") {
    res.status(405).json({ error: "Method not allowed" });
    return;
  }

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    res.status(501).json({ error: "Serverless GEMINI_API_KEY is not configured." });
    return;
  }

  try {
    const body = typeof req.body === "string" ? JSON.parse(req.body) : req.body;
    const model = body?.model || "gemini-2.5-flash";
    const payload = body?.payload;
    if (!payload) {
      res.status(400).json({ error: "Missing Gemini payload." });
      return;
    }

    const upstream = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      }
    );

    const data = await upstream.json();
    res.status(upstream.status).json(data);
  } catch (error) {
    res.status(500).json({ error: error?.message || "Proxy request failed." });
  }
}
