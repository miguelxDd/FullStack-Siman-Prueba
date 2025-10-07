package com.simanPrueba.fullstack_bakend.dto;

import java.time.OffsetDateTime;

public class KardexFiltroDTO {
    public OffsetDateTime desde;
    public OffsetDateTime hasta;
    public Long productoId;
    public Long bodegaId;
    public Long ubicacionId;
    public String docRef;
    public int page = 0;
    public int size = 20;
    public String sort = "ocurridoEn,desc";
}
