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
import productosService from '../../services/productosService';
import './ProductosList.css';

/**
 * Módulo de Productos con DataTable lazy, paginación, ordenamiento, filtros.
 * 
 * Features:
 * - Lazy loading con backend Spring
 * - Paginación, ordenamiento, filtros por columna
 * - Global filter (búsqueda general)
 * - CRUD completo: Crear, Editar, Soft Delete, Restaurar
 * - React Hook Form con validaciones
 * - Toggle "Ver eliminados" (solo ADMIN)
 * - Exportar CSV
 * - Notificaciones Toast
 * - Accesibilidad (ARIA labels)
 */
const ProductosList = () => {
    const [productos, setProductos] = useState([]);
    const [totalRecords, setTotalRecords] = useState(0);
    const [loading, setLoading] = useState(false);
    const [globalFilter, setGlobalFilter] = useState('');
    const [selectedProductos, setSelectedProductos] = useState([]);
    const [productDialog, setProductDialog] = useState(false);
    const [producto, setProducto] = useState(null);
    const [includeDeleted, setIncludeDeleted] = useState(false);
    
    const toast = useRef(null);
    const dt = useRef(null);
    
    // Estado lazy de PrimeReact
    const [lazyParams, setLazyParams] = useState({
        first: 0,
        rows: 10,
        page: 0,
        sortField: 'id',
        sortOrder: 1,
        filters: {}
    });
    
    // React Hook Form
    const { control, handleSubmit, reset, formState: { errors } } = useForm({
        defaultValues: {
            codigo: '',
            nombre: '',
            unidadMedida: '',
            sku: ''
        }
    });
    
    // Usuario actual (verificar rol ADMIN)
    const [currentUser] = useState(() => {
        try {
            return JSON.parse(localStorage.getItem('user'));
        } catch {
            return null;
        }
    });
    
    const isAdmin = currentUser?.roles?.includes('ADMIN');
    
    /**
     * Cargar productos (lazy)
     */
    const loadProductos = async () => {
        setLoading(true);
        
        try {
            const response = await productosService.list(lazyParams, includeDeleted);
            
            setProductos(response.content || []);
            setTotalRecords(response.totalElements || 0);
            
        } catch (error) {
            console.error('Error cargando productos:', error);
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: 'No se pudieron cargar los productos',
                life: 3000
            });
        } finally {
            setLoading(false);
        }
    };
    
    useEffect(() => {
        loadProductos();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [lazyParams, includeDeleted]);
    
    /**
     * Handlers de DataTable lazy
     */
    const onPage = (event) => {
        setLazyParams(event);
    };
    
    const onSort = (event) => {
        setLazyParams(event);
    };
    
    const onFilter = (event) => {
        event.first = 0; // Reset a primera página al filtrar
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
    
    /**
     * Abrir dialog para nuevo producto
     */
    const openNew = () => {
        setProducto(null);
        reset({
            codigo: '',
            nombre: '',
            unidadMedida: '',
            sku: ''
        });
        setProductDialog(true);
    };
    
    /**
     * Abrir dialog para editar
     */
    const editProducto = (producto) => {
        setProducto(producto);
        reset({
            codigo: producto.codigo,
            nombre: producto.nombre,
            unidadMedida: producto.unidadMedida || '',
            sku: producto.sku || ''
        });
        setProductDialog(true);
    };
    
    /**
     * Confirmar eliminación (soft delete)
     */
    const confirmDeleteProducto = (producto) => {
        confirmDialog({
            message: `¿Está seguro de eliminar el producto "${producto.nombre}"?`,
            header: 'Confirmar Eliminación',
            icon: 'pi pi-exclamation-triangle',
            acceptClassName: 'p-button-danger',
            acceptLabel: 'Sí, eliminar',
            rejectLabel: 'Cancelar',
            accept: () => deleteProducto(producto)
        });
    };
    
    /**
     * Eliminar producto (soft delete)
     */
    const deleteProducto = async (producto) => {
        try {
            await productosService.softDelete(producto.id);
            loadProductos();
        } catch (error) {
            console.error('Error eliminando producto:', error);
        }
    };
    
    /**
     * Restaurar producto
     */
    const restoreProducto = async (producto) => {
        try {
            await productosService.restore(producto.id);
            loadProductos();
        } catch (error) {
            console.error('Error restaurando producto:', error);
        }
    };
    
    /**
     * Guardar producto (crear o actualizar)
     */
    const saveProducto = async (data) => {
        try {
            if (producto?.id) {
                // Actualizar
                await productosService.update(producto.id, data);
            } else {
                // Crear
                await productosService.create(data);
            }
            
            setProductDialog(false);
            setProducto(null);
            reset();
            loadProductos();
            
        } catch (error) {
            console.error('Error guardando producto:', error);
        }
    };
    
    /**
     * Exportar CSV
     */
    const exportCSV = () => {
        dt.current.exportCSV();
    };
    
    /**
     * Toolbar izquierda
     */
    const leftToolbarTemplate = () => {
        return (
            <div className="flex flex-wrap gap-2">
                <Button
                    label="Nuevo"
                    icon="pi pi-plus"
                    className="p-button-success"
                    onClick={openNew}
                    aria-label="Crear nuevo producto"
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
                            aria-label="Mostrar productos eliminados"
                        />
                    </div>
                )}
            </div>
        );
    };
    
    /**
     * Toolbar derecha
     */
    const rightToolbarTemplate = () => {
        return (
            <Button
                label="Exportar CSV"
                icon="pi pi-upload"
                className="p-button-help"
                onClick={exportCSV}
                aria-label="Exportar productos a CSV"
            />
        );
    };
    
    /**
     * Header de DataTable con búsqueda global
     */
    const header = (
        <div className="flex justify-content-between align-items-center">
            <h3 className="m-0">Productos</h3>
            <span className="p-input-icon-left">
                <i className="pi pi-search" />
                <InputText
                    type="search"
                    value={globalFilter}
                    onChange={onGlobalFilterChange}
                    placeholder="Buscar..."
                    aria-label="Buscar productos"
                />
            </span>
        </div>
    );
    
    /**
     * Template de columna Estado (badge)
     */
    const estadoBodyTemplate = (rowData) => {
        const severity = rowData.estado === 'ACTIVO' ? 'success' : 'danger';
        return <Badge value={rowData.estado} severity={severity} />;
    };
    
    /**
     * Template de columna Fecha (formato legible)
     */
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
    
    /**
     * Template de acciones
     */
    const actionBodyTemplate = (rowData) => {
        const isDeleted = rowData.deletedAt !== null && rowData.deletedAt !== undefined;
        
        return (
            <div className="flex gap-2">
                {!isDeleted && (
                    <>
                        <Button
                            icon="pi pi-pencil"
                            className="p-button-rounded p-button-success"
                            onClick={() => editProducto(rowData)}
                            tooltip="Editar"
                            tooltipOptions={{ position: 'top' }}
                            aria-label={`Editar producto ${rowData.nombre}`}
                        />
                        {isAdmin && (
                            <Button
                                icon="pi pi-trash"
                                className="p-button-rounded p-button-warning"
                                onClick={() => confirmDeleteProducto(rowData)}
                                tooltip="Eliminar"
                                tooltipOptions={{ position: 'top' }}
                                aria-label={`Eliminar producto ${rowData.nombre}`}
                            />
                        )}
                    </>
                )}
                
                {isDeleted && isAdmin && (
                    <Button
                        icon="pi pi-replay"
                        className="p-button-rounded p-button-info"
                        onClick={() => restoreProducto(rowData)}
                        tooltip="Restaurar"
                        tooltipOptions={{ position: 'top' }}
                        aria-label={`Restaurar producto ${rowData.nombre}`}
                    />
                )}
            </div>
        );
    };
    
    /**
     * Dialog footer
     */
    const productDialogFooter = (
        <div>
            <Button
                label="Cancelar"
                icon="pi pi-times"
                className="p-button-text"
                onClick={() => {
                    setProductDialog(false);
                    setProducto(null);
                    reset();
                }}
            />
            <Button
                label="Guardar"
                icon="pi pi-check"
                onClick={handleSubmit(saveProducto)}
            />
        </div>
    );
    
    return (
        <div className="productos-container">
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
                    value={productos}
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
                    selection={selectedProductos}
                    onSelectionChange={(e) => setSelectedProductos(e.value)}
                    responsiveLayout="scroll"
                    emptyMessage="No se encontraron productos"
                    className="datatable-productos"
                    rowsPerPageOptions={[5, 10, 25, 50]}
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
                    currentPageReportTemplate="Mostrando {first} a {last} de {totalRecords} productos"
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
                        field="unidadMedida"
                        header="Unidad"
                        sortable
                        filter
                        filterPlaceholder="Buscar por unidad"
                        style={{ minWidth: '120px' }}
                    />
                    <Column
                        field="sku"
                        header="SKU"
                        sortable
                        filter
                        filterPlaceholder="Buscar por SKU"
                        style={{ minWidth: '150px' }}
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
            
            {/* Dialog de Formulario */}
            <Dialog
                visible={productDialog}
                style={{ width: '600px' }}
                header={producto ? 'Editar Producto' : 'Nuevo Producto'}
                modal
                className="p-fluid"
                footer={productDialogFooter}
                onHide={() => {
                    setProductDialog(false);
                    setProducto(null);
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
                        <label htmlFor="unidadMedida" className="font-bold">
                            Unidad de Medida
                        </label>
                        <Controller
                            name="unidadMedida"
                            control={control}
                            rules={{
                                maxLength: {
                                    value: 20,
                                    message: 'Máximo 20 caracteres'
                                }
                            }}
                            render={({ field }) => (
                                <InputText
                                    id="unidadMedida"
                                    {...field}
                                    className={errors.unidadMedida ? 'p-invalid' : ''}
                                    placeholder="Ej: UNIDAD, KG, LITRO"
                                />
                            )}
                        />
                        {errors.unidadMedida && (
                            <small className="p-error">
                                {errors.unidadMedida.message}
                            </small>
                        )}
                    </div>
                    
                    <div className="field">
                        <label htmlFor="sku" className="font-bold">
                            SKU
                        </label>
                        <Controller
                            name="sku"
                            control={control}
                            rules={{
                                maxLength: {
                                    value: 50,
                                    message: 'Máximo 50 caracteres'
                                }
                            }}
                            render={({ field }) => (
                                <InputText
                                    id="sku"
                                    {...field}
                                    className={errors.sku ? 'p-invalid' : ''}
                                />
                            )}
                        />
                        {errors.sku && (
                            <small className="p-error">
                                {errors.sku.message}
                            </small>
                        )}
                    </div>
                </form>
            </Dialog>
        </div>
    );
};

export default ProductosList;
