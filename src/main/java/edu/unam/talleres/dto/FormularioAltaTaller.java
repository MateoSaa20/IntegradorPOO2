package edu.unam.talleres.dto;

public record FormularioAltaTaller(String nombre, String fecha, String fechaLimite, String cupo, String error,
        String mensaje) {

    public static FormularioAltaTaller vacio() {
        return new FormularioAltaTaller("", "", "", "", null, null);
    }

    public static FormularioAltaTaller conMensaje(String mensaje) {
        return new FormularioAltaTaller("", "", "", "", null, mensaje);
    }

    public static FormularioAltaTaller conError(String nombre, String fecha, String fechaLimite, String cupo,
            String error) {
        return new FormularioAltaTaller(nombre, fecha, fechaLimite, cupo, error, null);
    }
}
