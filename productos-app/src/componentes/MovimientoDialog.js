import React, { useState, useEffect } from 'react';
import { Dialog } from 'primereact/dialog';
import { Button } from 'primereact/button';
import { InputText } from 'primereact/inputtext';
import { Dropdown } from 'primereact/dropdown';
import { AutoComplete } from 'primereact/autocomplete';
import { useForm, Controller } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { useListarBodegasQuery, useListarUbicacionesQuery, useLazyListarProductosQuery } from '../store/slices/apiSlice';

const schema = z.object({
  tipo: z.enum(['IN','OUT','ADJUST']),
  bodegaId: z.number().min(1, 'Selecciona una bodega'),
  ubicacionId: z.number().min(1, 'Selecciona una ubicación'),
  lineas: z.array(z.object({ productoId: z.number().min(1), cantidad: z.string().regex(/^[0-9]+(\.[0-9]+)?$/, 'Cantidad inválida') })),
  motivo: z.string().optional(),
});

export default function MovimientoDialog({ visible, onHide, onSubmitInitial }) {
  const { control, handleSubmit, reset, formState: { errors } } = useForm({ resolver: zodResolver(schema), defaultValues: { tipo: 'IN', bodegaId: 0, ubicacionId: 0, lineas: [{ productoId: 0, cantidad: '' }], motivo: '' } });

  const submit = (data) => {
    onSubmitInitial(data);
    reset();
  };

  const tipos = [ { label: 'Entradas (IN)', value: 'IN' }, { label: 'Salidas (OUT)', value: 'OUT' }, { label: 'Ajuste (ADJUST)', value: 'ADJUST' } ];

  const { data: bodegas = [] } = useListarBodegasQuery();
  const { data: ubicaciones = [] } = useListarUbicacionesQuery();

  const bodegasOptions = bodegas.map(b => ({ label: b.nombre || b.name || `Bodega ${b.id}`, value: b.id }));
  const ubicacionesOptions = ubicaciones.map(u => ({ label: u.codigo || `U-${u.id}`, value: u.id }));

  return (
    <Dialog header="Movimiento" visible={visible} style={{ width: '640px' }} onHide={onHide}>
      <form onSubmit={handleSubmit(submit)} className="p-fluid p-formgrid p-grid">
        <div className="p-field p-col-12 p-md-6">
          <label>Tipo</label>
          <Controller name="tipo" control={control} render={({ field }) => (
            <Dropdown value={field.value} options={tipos} onChange={(e) => field.onChange(e.value)} placeholder="Selecciona tipo" />
          )} />
          {errors.tipo && <small className="p-error">{errors.tipo.message}</small>}
        </div>

        <div className="p-field p-col-12 p-md-6">
          <label>Bodega</label>
          <Controller name="bodegaId" control={control} render={({ field }) => (
            <Dropdown value={field.value} options={bodegasOptions} onChange={(e) => field.onChange(e.value)} placeholder="Selecciona bodega" />
          )} />
          {errors.bodegaId && <small className="p-error">{errors.bodegaId.message}</small>}
        </div>

        <div className="p-field p-col-12 p-md-6">
          <label>Ubicación</label>
          <Controller name="ubicacionId" control={control} render={({ field }) => (
            <Dropdown value={field.value} options={ubicacionesOptions} onChange={(e) => field.onChange(e.value)} placeholder="Selecciona ubicación" />
          )} />
          {errors.ubicacionId && <small className="p-error">{errors.ubicacionId.message}</small>}
        </div>

        <div className="p-field p-col-12 p-md-6">
          <label>Producto</label>
          {/* Componente interno para manejar AutoComplete y hooks correctamente */}
          {/**
           * ProductSelect props:
           * - value: id del producto (number)
           * - onChange: callback con id (number)
           * - options: arreglo [{label, value}]
           */}
          {(() => {
            function ProductSelect({ value, onChange }) {
              const [fetchProductos, { data: productosRemote }] = useLazyListarProductosQuery();
              const [suggestions, setSuggestions] = useState([]);
              const [selectedOption, setSelectedOption] = useState(null);
              const [inputValue, setInputValue] = useState('');
              const debounceRef = React.useRef(null);

              useEffect(() => {
                if (productosRemote) {
                  const opts = productosRemote.map(p => ({ label: p.nombre, value: p.id }));
                  setSuggestions(opts);
                  // Si venimos buscando por id (value) y hay un resultado que coincide, seleccionar el primero
                  if (value) {
                    const found = opts.find(o => o.value === value);
                    if (found) {
                      setSelectedOption(found);
                      setInputValue(found.label);
                    }
                  }
                }
              }, [productosRemote, value]);

              useEffect(() => {
                if (value) {
                  // intentar buscar el producto actual para mostrar label
                  fetchProductos(value.toString());
                } else {
                  setSelectedOption(null);
                  setInputValue('');
                }
              }, [value, fetchProductos]);

              const search = (e) => {
                const q = e.query || '';
                if (debounceRef.current) clearTimeout(debounceRef.current);
                if (!q) {
                  debounceRef.current = setTimeout(() => setSuggestions([]), 0);
                  setInputValue('');
                  return;
                }
                // actualizar el texto mostrado inmediatamente para no perder lo tecleado
                setInputValue(q);
                debounceRef.current = setTimeout(() => fetchProductos(q), 300);
              };

              const handleChange = (e) => {
                const v = e.value;
                // Cuando el usuario escribe, v será string; cuando selecciona, será el objeto {label,value}
                if (typeof v === 'string') {
                  setInputValue(v);
                  setSelectedOption(null);
                } else if (v && typeof v === 'object') {
                  setSelectedOption(v);
                  setInputValue(v.label);
                  onChange(v.value);
                } else {
                  setSelectedOption(null);
                  setInputValue('');
                  onChange(0);
                }
              };

              return (
                <AutoComplete
                  value={selectedOption || inputValue}
                  suggestions={suggestions}
                  completeMethod={search}
                  field="label"
                  dropdown
                  onChange={handleChange}
                  placeholder="Busca y selecciona producto"
                />
              );
            }

            return (
              <Controller name="lineas[0].productoId" control={control} render={({ field }) => (
                <ProductSelect value={field.value} onChange={(v) => field.onChange(v)} />
              )} />
            );
          })()}
        </div>

        <div className="p-field p-col-12 p-md-6">
          <label>Cantidad</label>
          <Controller name="lineas[0].cantidad" control={control} render={({ field }) => (
            <InputText value={field.value} onChange={(e) => field.onChange(e.target.value)} placeholder="Cantidad" />
          )} />
        </div>

        <div className="p-field p-col-12">
          <label>Motivo (opcional)</label>
          <Controller name="motivo" control={control} render={({ field }) => (
            <InputText value={field.value} onChange={(e) => field.onChange(e.target.value)} placeholder="Motivo" />
          )} />
        </div>

        <div className="p-col-12 flex gap-2 justify-end mt-4">
          <Button label="Cancelar" className="p-button-secondary" onClick={onHide} />
          <Button label="Enviar" icon="pi pi-check" type="submit" />
        </div>
      </form>
    </Dialog>
  );
}
