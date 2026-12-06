package edu.unam.talleres.controlador;

import edu.unam.talleres.dto.FormularioCierre;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.servicio.CierreService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/inscripciones")
public class CierreController {

    private final CierreService cierres;

    public CierreController(CierreService cierres) {
        this.cierres = cierres;
    }

    @GetMapping("/cerrar")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        model.addAttribute("formulario", new FormularioCierre(cierres.talleres(), "", null,
                mensaje == null ? null : mensaje.toString()));
        return "cerrar/formulario";
    }

    @PostMapping("/cerrar")
    public String confirmar(@RequestParam(required = false) String tallerId, Model model,
            RedirectAttributes redirect) {
        try {
            cierres.cerrar(taller(tallerId));
            redirect.addFlashAttribute("mensaje", "Inscripción del taller cerrada.");
            return "redirect:/inscripciones/cerrar";
        } catch (InscripcionException ex) {
            model.addAttribute("formulario", new FormularioCierre(cierres.talleres(),
                    tallerId == null ? "" : tallerId, ex.getMessage(), null));
            return "cerrar/formulario";
        }
    }

    private Long taller(String texto) {
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw new InscripcionException("El taller es obligatorio.");
        }
    }
}
