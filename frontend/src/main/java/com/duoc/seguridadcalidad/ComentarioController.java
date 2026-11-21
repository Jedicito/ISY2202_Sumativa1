package com.duoc.seguridadcalidad;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** [Privadas] Publicar comentarios y ver sus fotos. Solo usuarios autenticados. */
@Controller
public class ComentarioController {

    private final EventoService eventoService;

    public ComentarioController(EventoService eventoService) {
        this.eventoService = eventoService;
    }

    /** Publica el comentario y vuelve al detalle del evento con un mensaje. */
    @PostMapping("/eventos/{id}/comentarios")
    public String publicar(@PathVariable Long id,
                           @RequestParam(defaultValue = "") String texto,
                           @RequestParam(defaultValue = "0") int estrellas,
                           @RequestParam(required = false) String videoUrl,
                           @RequestParam(required = false) MultipartFile foto,
                           RedirectAttributes flash,
                           HttpServletRequest request, HttpServletResponse response) {
        try {
            eventoService.publicarComentario(id, texto, estrellas, videoUrl, foto);
            flash.addFlashAttribute("comentarioExito", "Tu comentario fue publicado.");
        } catch (ComentarioRechazadoException e) {
            flash.addFlashAttribute("comentarioError", e.getMessage());
        } catch (SesionExpiradaException e) {
            new SecurityContextLogoutHandler().logout(request, response,
                    SecurityContextHolder.getContext().getAuthentication());
            return "redirect:/login?expirada";
        }
        return "redirect:/eventos/" + id + "#comentarios";
    }

    /**
     * Foto de un comentario. El navegador no tiene el token JWT, por eso el
     * frontend la pide al backend con el token de la sesión y la entrega.
     */
    @GetMapping("/comentarios/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        try {
            return eventoService.fotoComentario(id);
        } catch (SesionExpiradaException e) {
            return ResponseEntity.status(401).build();
        }
    }
}
