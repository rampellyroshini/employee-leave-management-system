// Session & role guard utilities
window.ELMS_AUTH = (function () {
  const TOKEN_KEY = "elms_token";
  const USER_KEY = "elms_user";

  function saveSession(authResponse) {
    localStorage.setItem(TOKEN_KEY, authResponse.token);
    localStorage.setItem(USER_KEY, JSON.stringify(authResponse.user));
  }

  function getToken() {
    return localStorage.getItem(TOKEN_KEY);
  }

  function getUser() {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function updateCachedUser(user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }

  function logout() {
    clearSession();
    window.location.href = "login.html";
  }

  function dashboardForRole(role) {
    if (role === "ADMIN") return "admin-dashboard.html";
    if (role === "MANAGER") return "manager-dashboard.html";
    return "employee-dashboard.html";
  }

  function requireAuth(allowedRoles) {
    const token = getToken();
    const user = getUser();
    if (!token || !user) {
      window.location.href = "login.html";
      return null;
    }
    if (Array.isArray(allowedRoles) && allowedRoles.length > 0 && !allowedRoles.includes(user.role)) {
      window.location.href = dashboardForRole(user.role);
      return null;
    }
    return user;
  }

  return {
    saveSession,
    getToken,
    getUser,
    updateCachedUser,
    clearSession,
    logout,
    dashboardForRole,
    requireAuth,
  };
})();
