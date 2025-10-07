import React, { useState, useEffect, useRef } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toolbar } from 'primereact/toolbar';
import { Dialog } from 'primereact/dialog';
import { InputText } from 'primereact/inputtext';
import { InputSwitch } from 'primereact/inputswitch';
import { Badge } from 'primereact/badge';
import { ConfirmDialog, confirmDialog } from 'primereact/confirmdialog';
import { Toast } from 'primereact/toast';
import { useForm, Controller } from 'react-hook-form';
import bodegasService from '../../services/bodegasService';
import './BodegasList.css';

/**
 * Módulo de Bodegas - Gestión de almacenes
 * 
 * Features:
 * - CRUD completo con soft delete
 * - DataTable lazy con paginación, ordenamiento, filtros
 * - Toggle "Ver eliminados" (ADMIN)
 * - Validaciones con React Hook Form
 * - Exportar CSV
 */
const BodegasList = () => {
    const [bodegas, setBodegas] = useState([]);
    const [totalRecords, setTotalRecords] = useState(0);
    const [loading, setLoading] = useState(false);
    const [globalFilter, setGlobalFilter] = useState('');
    const [bodegaDialog, setBodegaDialog] = useState(false);
    const [bodega, setBodega] = useState(null);
    const [includeDeleted, setIncludeDeleted] = useState(false);
    
    const toast = useRef(null);
    const dt = useRef(null);
    
    const [lazyParams, setLazyParams] = useState({
        first: 0,
        rows: 10,
        page: 0,
        sortField: 'id',
        sortOrder: 1,
        filters: {}
    });
    
    const { control, handleSubmit, reset, formState: { errors } } = useForm({
        defaultValues: {
            codigo: '',
            nombre: '',
            ubicacion: '',
            responsable: ''
        }
    });
    
    const [currentUser] = useState(() => {
        try {
            return JSON.parse(localStorage.getItem('user'));
        } catch {
            return null;
        }
    });
    
    const isAdmin = currentUser?.roles?.includes('ADMIN');
    
    /**
     * Cargar bodegas
     */
    const loadBodegas = async () => {
        setLoading(true);
        
        try {
            const response = await bodegasService.list(lazyParams, includeDeleted);
            
            setBodegas(response.content || []);
            setTotalRecords(response.totalElements || 0);
            
        } catch (error) {
            console.error('Error cargando bodegas:', error);
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: 'No se pudieron cargar las bodegas',
                life: 3000
            });
        } finally {
            setLoading(false);
        }
    };
    
    useEffect(() => {
        loadBodegas();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [lazyParams, includeDeleted]);
    
    const onPage = (event) => {
        setLazyParams(event);
    };
    
    const onSort = (event) => {
        setLazyParams(event);
    };
    
    const onFilter = (event) => {
        event.first = 0;
        setLazyParams(event);
    };
    
    const onGlobalFilterChange = (e) => {
        const value = e.target.value;
        setGlobalFilter(value);
        
        const _lazyParams = { ...lazyParams };
        _lazyParams.globalFilter = value;
        _lazyParams.first = 0;
        
        setLazyParams(_lazyParams);
    };
    
    const openNew = () => {
        setBodega(null);
        reset({
            codigo: '',
            nombre: '',
            ubicacion: '',
            responsable: ''
        });
        setBodegaDialog(true);
    };
    
    const editBodega = (bodega) => {
        setBodega(bodega);
        reset({
            codigo: bodega.codigo,
            nombre: bodega.nombre,
            ubicacion: bodega.ubicacion || '',
            responsable: bodega.responsable || ''
        });
        setBodegaDialog(true);
    };
    
    const confirmDeleteBodega = (bodega) => {
        confirmDialog({
            message: `¿Está seguro de eliminar la bodega "${bodega.nombre}"?`,
            header: 'Confirmar Eliminación',
            icon: 'pi pi-exclamation-triangle',
            acceptClassName: 'p-button-danger',
            acceptLabel: 'Sí, eliminar',
            rejectLabel: 'Cancelar',
            accept: () => deleteBodega(bodega)
        });
    };
    
    const deleteBodega = async (bodega) => {
        try {
            await bodegasService.softDelete(bodega.id);
            loadBodegas();
        } catch (error) {
            console.error('Error eliminando bodega:', error);
        }
    };
    
    const restoreBodega = async (bodega) => {
        try {
            await bodegasService.restore(bodega.id);
            loadBodegas();
        } catch (error) {
            console.error('Error restaurando bodega:', error);
        }
    };
    
    const saveBodega = async (data) => {
        try {
            if (bodega?.id) {
                await bodegasService.update(bodega.id, data);
            } else {
                await bodegasService.create(data);
            }
            
            setBodegaDialog(false);
            setBodega(null);
            reset();
            loadBodegas();
            
        } catch (error) {
            console.error('Error guardando bodega:', error);
        }
    };
    
    const exportCSV = () => {
        dt.current.exportCSV();
    };
    
    const leftToolbarTemplate = () => {
        return (
            <div className="flex flex-wrap gap-2">
                <Button
                    label="Nueva"
                    icon="pi pi-plus"
                    className="p-button-success"
                    onClick={openNew}
                    aria-label="Crear nueva bodega"
                />
                
                {isAdmin && (
                    <div className="flex align-items-center ml-3">
                        <label htmlFor="includeDeleted" className="mr-2">
                            Ver eliminados
                        </label>
                        <InputSwitch
                            id="includeDeleted"
                            checked={includeDeleted}
                            onChange={(e) => setIncludeDeleted(e.value)}
                            aria-label="Mostrar bodegas eliminadas"
                        />
                    </div>
                )}
            </div>
        );
    };
    
    const rightToolbarTemplate = () => {
        return (
            <Button
                label="Exportar CSV"
                icon="pi pi-upload"
                className="p-button-help"
                onClick={exportCSV}
                aria-label="Exportar bodegas a CSV"
            />
        );
    };
    
    const header = (
        <div className="flex justify-content-between align-items-center">
            <h3 className="m-0">Bodegas</h3>
            <span className="p-input-icon-left">
                <i className="pi pi-search" />
                <InputText
                    type="search"
                    value={globalFilter}
                    onChange={onGlobalFilterChange}
                    placeholder="Buscar..."
                    aria-label="Buscar bodegas"
                />
            </span>
        </div>
    );
    
    const estadoBodyTemplate = (rowData) => {
        const severity = rowData.estado === 'ACTIVA' ? 'success' : 'danger';
        return <Badge value={rowData.estado} severity={severity} />;
    };
    
    const fechaBodyTemplate = (rowData, field) => {
        if (!rowData[field]) return '-';
        return new Date(rowData[field]).toLocaleString('es-ES', {
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit'
        });
    };
    
    const actionBodyTemplate = (rowData) => {
        const isDeleted = rowData.deletedAt !== null && rowData.deletedAt !== undefined;
        
        return (
            <div className="flex gap-2">
                {!isDeleted && (
                    <>
                        <Button
                            icon="pi pi-pencil"
                            className="p-button-rounded p-button-success"
                            onClick={() => editBodega(rowData)}
                            tooltip="Editar"
                            tooltipOptions={{ position: 'top' }}
                            aria-label={`Editar bodega ${rowData.nombre}`}
                        />
                        {isAdmin && (
                            <Button
                                icon="pi pi-trash"
                                className="p-button-rounded p-button-warning"
                                onClick={() => confirmDeleteBodega(rowData)}
                                tooltip="Eliminar"
                                tooltipOptions={{ position: 'top' }}
                                aria-label={`Eliminar bodega ${rowData.nombre}`}
                            />
                        )}
                    </>
                )}
                
                {isDeleted && isAdmin && (
                    <Button
                        icon="pi pi-replay"
                        className="p-button-rounded p-button-info"
                        onClick={() => restoreBodega(rowData)}
                        tooltip="Restaurar"
                        tooltipOptions={{ position: 'top' }}
                        aria-label={`Restaurar bodega ${rowData.nombre}`}
                    />
                )}
            </div>
        );
    };
    
    const bodegaDialogFooter = (
        <div>
            <Button
                label="Cancelar"
                icon="pi pi-times"
                className="p-button-text"
                onClick={() => {
                    setBodegaDialog(false);
                    setBodega(null);
                    reset();
                }}
            />
            <Button
                label="Guardar"
                icon="pi pi-check"
                onClick={handleSubmit(saveBodega)}
            />
        </div>
    );
    
    return (
        <div className="bodegas-container">
            <Toast ref={toast} />
            <ConfirmDialog />
            
            <div className="card">
                <Toolbar
                    className="mb-4"
                    left={leftToolbarTemplate}
                    right={rightToolbarTemplate}
                />
                
                <DataTable
                    ref={dt}
                    value={bodegas}
                    lazy
                    paginator
                    rows={lazyParams.rows}
                    totalRecords={totalRecords}
                    loading={loading}
                    first={lazyParams.first}
                    onPage={onPage}
                    onSort={onSort}
                    sortField={lazyParams.sortField}
                    sortOrder={lazyParams.sortOrder}
                    onFilter={onFilter}
                    filters={lazyParams.filters}
                    header={header}
                    dataKey="id"
                    responsiveLayout="scroll"
                    emptyMessage="No se encontraron bodegas"
                    className="datatable-bodegas"
                    rowsPerPageOptions={[5, 10, 25, 50]}
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
                    currentPageReportTemplate="Mostrando {first} a {last} de {totalRecords} bodegas"
                >
                    <Column
                        field="codigo"
                        header="Código"
                        sortable
                        filter
                        filterPlaceholder="Buscar por código"
                        style={{ minWidth: '150px' }}
                    />
                    <Column
                        field="nombre"
                        header="Nombre"
                        sortable
                        filter
                        filterPlaceholder="Buscar por nombre"
                        style={{ minWidth: '250px' }}
                    />
                    <Column
                        field="ubicacion"
                        header="Ubicación"
                        sortable
                        filter
                        filterPlaceholder="Buscar por ubicación"
                        style={{ minWidth: '200px' }}
                    />
                    <Column
                        field="responsable"
                        header="Responsable"
                        sortable
                        filter
                        filterPlaceholder="Buscar por responsable"
                        style={{ minWidth: '200px' }}
                    />
                    <Column
                        field="estado"
                        header="Estado"
                        body={estadoBodyTemplate}
                        sortable
                        filter
                        filterPlaceholder="Buscar por estado"
                        style={{ minWidth: '120px' }}
                    />
                    <Column
                        field="createdAt"
                        header="Creado"
                        body={(rowData) => fechaBodyTemplate(rowData, 'createdAt')}
                        sortable
                        style={{ minWidth: '180px' }}
                    />
                    <Column
                        field="updatedAt"
                        header="Actualizado"
                        body={(rowData) => fechaBodyTemplate(rowData, 'updatedAt')}
                        sortable
                        style={{ minWidth: '180px' }}
                    />
                    <Column
                        body={actionBodyTemplate}
                        exportable={false}
                        style={{ minWidth: '120px' }}
                        header="Acciones"
                    />
                </DataTable>
            </div>
            
            <Dialog
                visible={bodegaDialog}
                style={{ width: '600px' }}
                header={bodega ? 'Editar Bodega' : 'Nueva Bodega'}
                modal
                className="p-fluid"
                footer={bodegaDialogFooter}
                onHide={() => {
                    setBodegaDialog(false);
                    setBodega(null);
                    reset();
                }}
            >
                <form>
                    <div className="field">
                        <label htmlFor="codigo" className="font-bold">
                            Código <span className="text-red-500">*</span>
                        </label>
                        <Controller
                            name="codigo"
                            control={control}
                            rules={{
                                required: 'El código es obligatorio',
                                pattern: {
                                    value: /^[A-Z0-9-]+$/,
                                    message: 'Solo letras mayúsculas, números y guiones'
                                },
                                maxLength: {
                                    value: 20,
                                    message: 'Máximo 20 caracteres'
                                }
                            }}
                            render={({ field }) => (
                                <InputText
                                    id="codigo"
                                    {...field}
                                    className={errors.codigo ? 'p-invalid' : ''}
                                    aria-describedby="codigo-error"
                                />
                            )}
                        />
                        {errors.codigo && (
                            <small id="codigo-error" className="p-error">
                                {errors.codigo.message}
                            </small>
                        )}
                    </div>
                    
                    <div className="field">
                        <label htmlFor="nombre" className="font-bold">
                            Nombre <span className="text-red-500">*</span>
                        </label>
                        <Controller
                            name="nombre"
                            control={control}
                            rules={{
                                required: 'El nombre es obligatorio',
                                maxLength: {
                                    value: 200,
                                    message: 'Máximo 200 caracteres'
                                }
                            }}
                            render={({ field }) => (
                                <InputText
                                    id="nombre"
                                    {...field}
                                    className={errors.nombre ? 'p-invalid' : ''}
                                    aria-describedby="nombre-error"
                                />
                            )}
                        />
                        {errors.nombre && (
                            <small id="nombre-error" className="p-error">
                                {errors.nombre.message}
                            </small>
                        )}
                    </div>
                    
                    <div className="field">
                        <label htmlFor="ubicacion" className="font-bold">
                            Ubicación
                        </label>
                        <Controller
                            name="ubicacion"
                            control={control}
                            rules={{
                                maxLength: {
                                    value: 255,
                                    message: 'Máximo 255 caracteres'
                                }
                            }}
                            render={({ field }) => (
                                <InputText
                                    id="ubicacion"
                                    {...field}
                                    className={errors.ubicacion ? 'p-invalid' : ''}
                                    placeholder="Ej: Edificio A, Piso 2"
                                />
                            )}
                        />
                        {errors.ubicacion && (
                            <small className="p-error">
                                {errors.ubicacion.message}
                            </small>
                        )}
                    </div>
                    
                    <div className="field">
                        <label htmlFor="responsable" className="font-bold">
                            Responsable
                        </label>
                        <Controller
                            name="responsable"
                            control={control}
                            rules={{
                                maxLength: {
                                    value: 200,
                                    message: 'Máximo 200 caracteres'
                                }
                            }}
                            render={({ field }) => (
                                <InputText
                                    id="responsable"
                                    {...field}
                                    className={errors.responsable ? 'p-invalid' : ''}
                                    placeholder="Ej: Juan Pérez"
                                />
                            )}
                        />
                        {errors.responsable && (
                            <small className="p-error">
                                {errors.responsable.message}
                            </small>
                        )}
                    </div>
                </form>
            </Dialog>
        </div>
    );
};

export default BodegasList;
