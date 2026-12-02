/* Scripting of the DashboardDialog of the dealer portal.
 *
 * The Freya frame keeps the page behind a progress loader while it starts up. A PrimeFaces chart
 * that runs its first render into a canvas nobody can see comes out empty and stays empty, so the
 * dealer would be looking at three blank boxes until they touched a filter. Rendering the dashboard
 * once more after the window has finished loading - and the loader is gone - is what makes the
 * charts appear on their own.
 *
 * The remote command that does the rendering is declared in the dialog as kitamuraInitDashboard.
 */
(function () {
  "use strict";

  window.addEventListener("load", function () {
    if (typeof window.kitamuraInitDashboard === "function") {
      window.kitamuraInitDashboard();
    }
  });
})();
