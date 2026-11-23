export const address = "192.168.1.3";

export const API = import.meta.env.VITE_BACKEND_API_URL || "https://holoroom.onrender.com";

export const logAction = async (action, details = "") => {
  const userId = localStorage.getItem("userId");
  const token = localStorage.getItem("token");
  if (!userId || !token) return;
  try {
    await myFetch(`${API}/api/logs/create`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({
        action,
        details,
        userId: parseInt(userId),
      }),
    });
  } catch (e) {
    // silent — logging shouldn't break user flow
    console.warn("log failed:", e);
  }
};

export const myFetch = async (url, options = {}) => {
  // Define the headers you want attached to EVERY request
  const defaultHeaders = {
    ...options.headers // This ensures you don't overwrite headers passed in specific calls
  };

  const authorizationHeader = Object.keys(defaultHeaders).find(
    (header) => header.toLowerCase() === "authorization"
  );
  const currentToken = localStorage.getItem("token");
  if (authorizationHeader && currentToken) {
    defaultHeaders[authorizationHeader] = `Bearer ${currentToken}`;
  }

  // Call the native fetch with your new default headers
  return fetch(url, {
    ...options,
    headers: defaultHeaders,
  });
};