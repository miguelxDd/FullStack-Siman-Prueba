package com.simanPrueba.fullstack_bakend.dto;

import java.util.List;

public class MovimientoCrearDTO {
    public String tipo; // IN|OUT|ADJUST
    public String refDoc;
    public Long bodegaId;
    public Long ubicacionId;
    public String motivo;
    public List<LineaDTO> lineas;
    public String clientRequestId;

    public static class LineaDTO {
        public Long productoId;
        public java.math.BigDecimal cantidad;
        public String nota;
    }
}
