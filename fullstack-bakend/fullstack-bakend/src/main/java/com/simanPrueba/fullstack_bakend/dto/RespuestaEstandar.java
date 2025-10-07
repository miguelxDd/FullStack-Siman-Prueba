package com.simanPrueba.fullstack_bakend.dto;

public class RespuestaEstandar {
    public boolean ok;
    public String mensaje;
    public Object data;
    public Object errores;

    public RespuestaEstandar(boolean ok, String mensaje, Object data) {
        this.ok = ok; this.mensaje = mensaje; this.data = data;
    }

    public static RespuestaEstandar ok(Object data) { return new RespuestaEstandar(true, null, data); }
    public static RespuestaEstandar error(String mensaje) { return new RespuestaEstandar(false, mensaje, null); }
}
