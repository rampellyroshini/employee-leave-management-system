// Central API configuration
// Local development points to http://localhost:8080/api
// Before deploying to Azure Static Web Apps, update PROD_API_URL to your Azure App Service HTTPS URL.
(function () {
  const isLocal =
    window.location.hostname === "localhost" ||
    window.location.hostname === "127.0.0.1" ||
    window.location.protocol === "file:";

  const PROD_API_URL = "https://employee-leave-api-roshini-cyh2egcbd2h3e8f2.swedencentral-01.azurewebsites.net/api";

  window.ELMS_CONFIG = {
    API_BASE_URL: isLocal ? "http://localhost:8080/api" : PROD_API_URL,
  };
})();
