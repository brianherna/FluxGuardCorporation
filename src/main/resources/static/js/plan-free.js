/**
 * Dashboard del plan Free. El cliente ve su circuito principal en tiempo real y lo demás de Premium aparece
 * con candado; al tocarlo se abre una ventana que lo lleva a hacerse Premium (pago.html?plan=standard,
 * que en las URL sigue llamándose "standard").
 */
(function () {
  var PAGO_PREMIUM = "pago.html?plan=standard";
  var BENEFICIOS = [
    ["bi-diagram-3-fill", "Hasta 5 circuitos o zonas"],
    ["bi-bell-fill", "Alertas por sobrecarga y picos de consumo"],
    ["bi-cash-coin", "Estimación de costo con tu tarifa"],
    ["bi-file-earmark-pdf-fill", "Reportes en PDF y datos en CSV"],
    ["bi-clock-history", "12 meses de historial"],
  ];

  function lista() {
    return BENEFICIOS.map(function (b) {
      return '<li><i class="bi ' + b[0] + '" aria-hidden="true"></i> ' + b[1] + "</li>";
    }).join("");
  }

  var ventana = null;
  function crearVentana() {
    var div = document.createElement("div");
    div.className = "modal fade premium-ventana";
    div.id = "ventanaPremium";
    div.tabIndex = -1;
    div.setAttribute("aria-labelledby", "ventanaPremiumTitulo");
    div.setAttribute("aria-hidden", "true");
    div.innerHTML =
      '<div class="modal-dialog modal-dialog-centered"><div class="modal-content">' +
      '<div class="modal-header"><h2 class="modal-title fs-4" id="ventanaPremiumTitulo">' +
      '<i class="bi bi-stars me-2" aria-hidden="true"></i>Función Premium</h2>' +
      '<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button></div>' +
      '<div class="modal-body"><p class="mb-1"><strong id="ventanaPremiumFuncion"></strong> es parte del plan Premium.</p>' +
      '<p class="mb-0">Por $499 MXN al mes desbloqueas:</p><ul>' + lista() + "</ul></div>" +
      '<div class="modal-footer border-0">' +
      '<button type="button" class="btn btn-link text-body-secondary" data-bs-dismiss="modal">Ahora no</button>' +
      '<a class="premium-boton" href="' + PAGO_PREMIUM + '">Hazte Premium <i class="bi bi-arrow-up-right" aria-hidden="true"></i></a>' +
      "</div></div></div>";
    document.body.appendChild(div);
    return div;
  }

  /** Abre la ventana que invita a hacerse Premium; sin Bootstrap, va directo al pago. */
  window.pedirPremium = function (funcion) {
    if (!window.bootstrap || !window.bootstrap.Modal) {
      window.location.href = PAGO_PREMIUM;
      return;
    }
    if (!ventana) ventana = crearVentana();
    ventana.querySelector("#ventanaPremiumFuncion").textContent = funcion;
    window.bootstrap.Modal.getOrCreateInstance(ventana).show();
  };

  function bloquear(elemento, funcion, detalle) {
    if (!elemento || elemento.classList.contains("bloqueado-premium")) return;
    elemento.classList.add("bloqueado-premium");
    var candado = document.createElement("button");
    candado.type = "button";
    candado.className = "candado-premium";
    candado.setAttribute("aria-label", funcion + ": desbloquear con Premium");
    candado.innerHTML =
      '<strong><i class="bi bi-lock-fill" aria-hidden="true"></i> Desbloquear con Premium</strong>' +
      (detalle ? "<small>" + detalle + "</small>" : "");
    candado.addEventListener("click", function () { window.pedirPremium(funcion); });
    elemento.appendChild(candado);
  }

  /** Cambia el dashboard a la vista del plan Free. */
  window.activarPlanFree = function (sub) {
    document.body.classList.add("plan-free");
    var texto = function (id, html) { var el = document.getElementById(id); if (el) el.innerHTML = html; };

    texto("dash-plan-chip", "PLAN FREE · GRATIS");
    texto("dropdown-plan-badge", '<i class="bi bi-stars me-1"></i> Plan Free');
    texto("dash-circuits-count", '<i class="bi bi-diagram-3-fill text-warning me-1"></i> 1 Circuito Habilitado');
    texto("badge-circuit-slots", "1 de 5 circuitos · Premium desbloquea 4 más");
    texto("dash-period-info", '<i class="bi bi-calendar-check-fill text-info me-1"></i> Sin costo · sin renovación');
    if (!sub.transaccionId) texto("dash-trans-id", '<i class="bi bi-receipt text-success me-1"></i> —');

    // Aviso grande debajo de la cabecera
    var cabecera = document.querySelector(".dash-card");
    if (cabecera && !document.querySelector(".premium-aviso")) {
      // div y no section: las secciones del sitio se pintan como bloques de color
      var aviso = document.createElement("div");
      aviso.className = "premium-aviso";
      aviso.setAttribute("role", "region");
      aviso.setAttribute("aria-label", "Hazte Premium");
      aviso.innerHTML =
        '<div style="position:relative;z-index:1">' +
        '<span class="premium-aviso-chip"><i class="bi bi-stars" aria-hidden="true"></i> Estás en el plan Free</span>' +
        "<h2>Desbloquea todo FluxGuard con Premium</h2>" +
        "<p>Ahora ves tu circuito principal en tiempo real. Con Premium tienes todo esto por $499 MXN al mes:</p>" +
        "<ul>" + lista() + "</ul></div>" +
        '<a class="premium-boton" href="' + PAGO_PREMIUM + '">Hazte Premium <i class="bi bi-arrow-up-right" aria-hidden="true"></i></a>';
      cabecera.insertAdjacentElement("afterend", aviso);
    }

    // En el menú de usuario, un acceso directo
    var insignia = document.getElementById("dropdown-plan-badge");
    if (insignia && !document.getElementById("menu-hazte-premium")) {
      var li = document.createElement("li");
      li.innerHTML = '<a class="dropdown-item fw-bold" id="menu-hazte-premium" href="' + PAGO_PREMIUM +
        '" style="color:#6b46e5"><i class="bi bi-rocket-takeoff-fill me-2"></i>Hazte Premium</a>';
      insignia.closest("li").insertAdjacentElement("afterend", li);
    }

    // Botones de reportes con candado
    ["btn-download-pdf", "btn-export-csv"].forEach(function (id) {
      var boton = document.getElementById(id);
      if (boton) {
        boton.classList.add("con-candado");
        boton.setAttribute("aria-label", boton.textContent.trim() + " (Premium)");
      }
    });

    // Estimación de costo y circuitos 2 a 5 bloqueados
    var tarjetas = document.querySelectorAll(".col-lg-4 > .dash-card");
    bloquear(tarjetas[0], "La estimación de costo con tu tarifa", "Calcula cuánto vas a pagar de luz");
    var circuitos = document.querySelectorAll("#circuits-container .circuit-row");
    for (var i = 1; i < circuitos.length; i++) {
      bloquear(circuitos[i], "Monitorear hasta 5 circuitos", i === 1 ? "Tu plan Free incluye 1 circuito" : "");
    }
  };
})();
