/* Scripting of the ServiceTicketOverviewDialog of the dealer portal.
 *
 * The Freya frame keeps the page behind a progress loader while it starts up. A PrimeFaces data
 * table that is not visible when its widget is created has its deferred render dropped, and with it
 * initRowExpansion() - loadedExpansionRows then stays undefined and the first click on a row toggler
 * dies in jQuery.inArray(). The dealer would be looking at a table whose rows do not open.
 *
 * Rendering the table once more after the window has finished loading is what makes the togglers
 * work; if that still did not seed loadedExpansionRows, it is seeded here as initRowExpansion would
 * have done.
 */
(function () {
  "use strict";

  var WIDGET = "ticketsTable";
  var INTERVAL_MS = 100;
  var MAX_TRIES = 20;

  function widget() {
    return typeof PF === "function" ? PF(WIDGET) : null;
  }

  function recover() {
    var table = widget();
    if (!table) {
      return;
    }
    table.render();

    var tries = 0;
    var poll = setInterval(function () {
      var current = widget();
      if (current && current.loadedExpansionRows !== undefined) {
        clearInterval(poll);
        return;
      }
      if (++tries > MAX_TRIES) {
        clearInterval(poll);
        if (current && current.loadedExpansionRows === undefined) {
          current.loadedExpansionRows = [];
        }
        return;
      }
      if (current) {
        current.render();
      }
    }, INTERVAL_MS);
  }

  if (document.readyState === "complete") {
    recover();
  } else {
    window.addEventListener("load", recover);
  }
})();
