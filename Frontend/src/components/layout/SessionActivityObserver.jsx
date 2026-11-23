import { useEffect } from "react";
import { API, myFetch } from "../../api";

const REFRESH_BEFORE_EXPIRATION_MS = 10 * 60 * 1000;
const RECENT_ACTIVITY_MS = 15 * 60 * 1000;
const CHECK_INTERVAL_MS = 60 * 1000;

const getTokenExpiration = (token) => {
  try {
    const encodedPayload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const paddedPayload = encodedPayload.padEnd(Math.ceil(encodedPayload.length / 4) * 4, "=");
    const payload = JSON.parse(atob(paddedPayload));
    return typeof payload.exp === "number" ? payload.exp * 1000 : null;
  } catch {
    return null;
  }
};

const SessionActivityObserver = () => {
  useEffect(() => {
    let active = true;
    let refreshInFlight = false;
    let lastRefreshAttemptAt = 0;
    let lastActivityAt = Date.now();

    const refreshIfNeeded = async () => {
      if (refreshInFlight) return;

      const token = localStorage.getItem("token");
      if (!token) return;

      const expiresAt = getTokenExpiration(token);
      if (expiresAt === null) {
        console.error("Unable to read the current session token expiration.");
        return;
      }

      const now = Date.now();
      if (expiresAt - now > REFRESH_BEFORE_EXPIRATION_MS) return;
      if (now - lastRefreshAttemptAt < CHECK_INTERVAL_MS) return;

      lastRefreshAttemptAt = now;
      refreshInFlight = true;
      try {
        const response = await myFetch(`${API}/api/auth/refresh`, {
          method: "POST",
          headers: { Authorization: `Bearer ${token}` },
        });

        if (response.status === 401 || response.status === 403) {
          localStorage.removeItem("token");
          localStorage.removeItem("role");
          localStorage.removeItem("loggedin");
          window.dispatchEvent(new Event("holoroom:session-expired"));
          return;
        }

        if (!response.ok) {
          throw new Error(`Session refresh failed (${response.status})`);
        }

        const result = await response.json();
        if (typeof result.token !== "string" || !result.token) {
          throw new Error("Session refresh response did not include a token.");
        }

        if (active && localStorage.getItem("token") === token) {
          localStorage.setItem("token", result.token);
        }
      } catch (error) {
        console.error(error);
      } finally {
        refreshInFlight = false;
      }
    };

    const onUserActivity = () => {
      lastActivityAt = Date.now();
      refreshIfNeeded();
    };

    const activityEvents = ["click", "pointerdown", "keydown", "scroll", "touchstart"];
    activityEvents.forEach((eventName) =>
      eventName === "scroll"
        ? document.addEventListener(eventName, onUserActivity, { capture: true, passive: true })
        : window.addEventListener(eventName, onUserActivity, { passive: true })
    );

    const onVisibilityChange = () => {
      if (document.visibilityState === "visible") onUserActivity();
    };
    document.addEventListener("visibilitychange", onVisibilityChange);

    const interval = setInterval(() => {
      if (Date.now() - lastActivityAt <= RECENT_ACTIVITY_MS) refreshIfNeeded();
    }, CHECK_INTERVAL_MS);

    return () => {
      active = false;
      clearInterval(interval);
      activityEvents.forEach((eventName) =>
        eventName === "scroll"
          ? document.removeEventListener(eventName, onUserActivity, true)
          : window.removeEventListener(eventName, onUserActivity)
      );
      document.removeEventListener("visibilitychange", onVisibilityChange);
    };
  }, []);

  return null;
};

export default SessionActivityObserver;
