package com.simanPrueba.fullstack_bakend.dto;

import java.time.OffsetDateTime;
import java.util.List;

public class MovimientoRespDTO {
    public Long id;
    public String numero;
    public String estado;
    public OffsetDateTime ocurridoEn;
    public String resumen;
    public Long usuarioId;
    public List<MovimientoCrearDTO.LineaDTO> lineas;
}
