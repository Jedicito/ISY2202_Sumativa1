package com.duoc.seguridadcalidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class HomeController {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EventoService eventoService;
    private final String urlPublica;

    public HomeController(EventoService eventoService, @Value("${app.url-publica}") String urlPublica) {
        this.eventoService = eventoService;
        this.urlPublica = urlPublica;
    }

    /** [Pública] Inicio: próximos eventos, destacados, avisos y acceso al login. */
    @GetMapping({"/", "/home"})
    public String home(Model model) {
        List<EventoResumen> eventos = eventoService.buscar(null, null, null, null, null);
        LocalDateTime ahora = LocalDateTime.now();
        model.addAttribute("proximos", eventos.stream()
                .filter(e -> e.fechaHora().isAfter(ahora))
                .toList());
        model.addAttribute("destacados", eventos.stream()
                .filter(EventoResumen::destacado)
                .toList());
        return "home";
    }

    /**
     * [Pública] Búsqueda por nombre, categoría, juego, ciudad y fecha.
     * Los filtros aplicados se muestran como texto (no dentro de atributos HTML).
     */
    @GetMapping("/buscar")
    public String buscar(@RequestParam(required = false) String nombre,
                         @RequestParam(required = false) String categoria,
                         @RequestParam(required = false) String juego,
                         @RequestParam(required = false) String ciudad,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         Model model) {
        List<String> filtros = new ArrayList<>();
        agregarFiltro(filtros, "Nombre", nombre);
        agregarFiltro(filtros, "Categoría", categoria);
        agregarFiltro(filtros, "Juego", juego);
        agregarFiltro(filtros, "Ciudad", ciudad);
        if (fecha != null) {
            filtros.add("Fecha: " + fecha.format(FORMATO_FECHA));
        }

        model.addAttribute("eventos", eventoService.buscar(nombre, categoria, juego, ciudad, fecha));
        model.addAttribute("filtros", filtros);
        return "buscar";
    }

    /**
     * [Privada] Detalle del evento con sus comentarios, valoración promedio y
     * enlaces para compartir. Solo usuarios autenticados.
     */
    @GetMapping("/eventos/{id}")
    public String detalle(@PathVariable Long id, Model model, Authentication autenticacion,
                          HttpServletRequest request, HttpServletResponse response) {
        try {
            EventoDetalle evento = eventoService.detalle(id);
            ComentariosEvento comentarios = eventoService.comentarios(id);
            model.addAttribute("evento", evento);
            model.addAttribute("comentarios", comentarios);
            model.addAttribute("yaComento", comentarios.comentarios().stream()
                    .anyMatch(c -> c.autor().equals(autenticacion.getName())));
            model.addAttribute("enlace", urlPublica + "/eventos/" + evento.id());
            return "evento";
        } catch (SesionExpiradaException e) {
            // El token ya no es válido: se cierra la sesión y se pide iniciar sesión de nuevo.
            new SecurityContextLogoutHandler().logout(request, response,
                    SecurityContextHolder.getContext().getAuthentication());
            return "redirect:/login?expirada";
        }
    }

    private static void agregarFiltro(List<String> filtros, String etiqueta, String valor) {
        if (StringUtils.hasText(valor)) {
            filtros.add(etiqueta + ": " + valor.trim());
        }
    }
}
