package edu.unam.talleres.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import edu.unam.talleres.dto.FormularioAltaTaller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.servicio.TallerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/talleres")
public class TallerController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final TallerService talleres;

    public TallerController(TallerService talleres) {
        this.talleres = talleres;
    }

    @GetMapping("/nuevo")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        FormularioAltaTaller formulario = mensaje != null
                ? FormularioAltaTaller.conMensaje(mensaje.toString())
                : FormularioAltaTaller.vacio();
        model.addAttribute("formulario", formulario);
        return "alta/formulario";
    }

    @PostMapping
    public String confirmar(@RequestParam(defaultValue = "") String nombre,
            @RequestParam(defaultValue = "") String fecha,
            @RequestParam(defaultValue = "") String fechaLimite,
            @RequestParam(defaultValue = "") String cupo, Model model, RedirectAttributes redirect) {
        try {
            talleres.darDeAlta(nombre, fecha(fecha, "La fecha de inicio"),
                    fecha(fechaLimite, "La fecha límite de inscripción"), cupo(cupo));
            redirect.addFlashAttribute("mensaje", "Taller dado de alta.");
            return "redirect:/talleres/nuevo";
        } catch (TallerException ex) {
            model.addAttribute("formulario",
                    FormularioAltaTaller.conError(nombre, fecha, fechaLimite, cupo, ex.getMessage()));
            return "alta/formulario";
        }
    }

    private LocalDate fecha(String texto, String campo) {
        try {
            return LocalDate.parse(texto.strip(), FORMATO_FECHA);
        } catch (DateTimeParseException ex) {
            throw new TallerException(campo + " se carga con formato dd/mm/aaaa.");
        }
    }

    private int cupo(String texto) {
        try {
            return Integer.parseInt(texto.strip());
        } catch (NumberFormatException ex) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
    }
}
