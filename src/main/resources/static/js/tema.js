/**
 * Tema claro u oscuro de la página. Se elige con el botón redondo de abajo a la izquierda y se recuerda en
 * este navegador. Cada página trae las dos hojas (styles.css y styles-oscuro.css) y aquí se enciende una.
 * Se carga en el <head>, justo después de las hojas, para que la página no parpadee con el tema equivocado.
 */
(function () {
  var CLAVE = "fluxg_tema";
  var raiz = document.documentElement;

  function guardado() {
    try { return localStorage.getItem(CLAVE) === "oscuro" ? "oscuro" : "claro"; } catch (e) { return "claro"; }
  }

  // Hojas de estilo y Bootstrap: se puede hacer antes de que exista el <body>
  function aplicarHojas(tema) {
    raiz.setAttribute("data-bs-theme", tema === "oscuro" ? "dark" : "light");
    raiz.setAttribute("data-tema", tema);
    var hojas = document.querySelectorAll("link[data-tema], style[data-tema]");
    for (var i = 0; i < hojas.length; i++) {
      hojas[i].media = hojas[i].getAttribute("data-tema") === tema ? "all" : "not all";
    }
  }

  // style="" con versión oscura y logos (letras oscuras en claro, blancas en oscuro)
  function aplicarElemento(el, tema) {
    if (el.hasAttribute && el.hasAttribute("data-estilo-oscuro")) {
      if (!el.hasAttribute("data-estilo-claro")) el.setAttribute("data-estilo-claro", el.getAttribute("style") || "");
      el.setAttribute("style", el.getAttribute(tema === "oscuro" ? "data-estilo-oscuro" : "data-estilo-claro"));
    }
    if (el.tagName === "IMG") {
      var src = el.getAttribute("src") || "";
      if (/fluxguard-logo(-full)?(-oscuro)?\.png/.test(src)) {
        el.setAttribute("src", src.replace(/(fluxguard-logo(?:-full)?)(?:-oscuro)?\.png/, tema === "oscuro" ? "$1-oscuro.png" : "$1.png"));
      }
    }
  }

  function aplicarPagina(tema) {
    var elementos = document.querySelectorAll("[data-estilo-oscuro], img[src*='fluxguard-logo']");
    for (var i = 0; i < elementos.length; i++) aplicarElemento(elementos[i], tema);
    var boton = document.getElementById("boton-tema");
    if (boton) {
      var oscuro = tema === "oscuro";
      boton.innerHTML = '<i class="bi ' + (oscuro ? "bi-sun-fill" : "bi-moon-stars-fill") + '" aria-hidden="true"></i>';
      boton.setAttribute("aria-label", oscuro ? "Cambiar a tema claro" : "Cambiar a tema oscuro");
      boton.setAttribute("title", oscuro ? "Tema claro" : "Tema oscuro");
      boton.setAttribute("aria-pressed", oscuro ? "true" : "false");
    }
  }

  function cambiar(tema) {
    try { localStorage.setItem(CLAVE, tema); } catch (e) { /* sin almacenamiento: dura solo esta visita */ }
    aplicarHojas(tema);
    aplicarPagina(tema);
  }

  function crearBoton() {
    var estilo = document.createElement("style");
    estilo.textContent =
      "#boton-tema{position:fixed;left:20px;bottom:20px;z-index:1080;width:48px;height:48px;border-radius:999px;" +
      "display:grid;place-items:center;font-size:20px;cursor:pointer;border:2px solid #6b46e5;" +
      "box-shadow:0 8px 24px rgba(60,40,140,.25);transition:transform .2s ease}" +
      "#boton-tema:hover{transform:scale(1.08)}" +
      "html[data-tema='claro'] #boton-tema{background:#1c1530;color:#ffd66b}" +
      "html[data-tema='oscuro'] #boton-tema{background:#f7f5fc;color:#6b46e5;border-color:#b9a7ff}" +
      "#boton-tema:focus-visible{outline:3px solid #b9a7ff;outline-offset:3px}";
    document.head.appendChild(estilo);
    var boton = document.createElement("button");
    boton.type = "button";
    boton.id = "boton-tema";
    boton.addEventListener("click", function () {
      cambiar(raiz.getAttribute("data-tema") === "oscuro" ? "claro" : "oscuro");
    });
    document.body.appendChild(boton);
  }

  aplicarHojas(guardado());

  document.addEventListener("DOMContentLoaded", function () {
    // Los <style> propios de cada página (dashboard, pago) aparecen después de este script
    aplicarHojas(guardado());
    crearBoton();
    aplicarPagina(guardado());
    // Lo que main.js dibuja después (logos del menú, avisos) también sigue el tema
    new MutationObserver(function (cambios) {
      var tema = raiz.getAttribute("data-tema");
      cambios.forEach(function (c) {
        c.addedNodes.forEach(function (n) {
          if (n.nodeType !== 1) return;
          aplicarElemento(n, tema);
          var hijos = n.querySelectorAll("[data-estilo-oscuro], img[src*='fluxguard-logo']");
          for (var i = 0; i < hijos.length; i++) aplicarElemento(hijos[i], tema);
        });
      });
    }).observe(document.body, { childList: true, subtree: true });
  });
})();
