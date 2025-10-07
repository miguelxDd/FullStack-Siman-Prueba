package com.simanPrueba.fullstack_bakend.dto;

public class ExistenciaFiltroDTO {
    public Long productoId;
    public Long bodegaId;
    public Long ubicacionId;
    public int page = 0;
    public int size = 20;
    public String sort = "productoId,asc";
}
