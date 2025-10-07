import React from "react";
import { useNavigate } from "react-router-dom";
import { Menubar } from "primereact/menubar";
import { Button } from "primereact/button";
import { obtenerRolDesdeToken } from "../api";

const Navbar = () => {
  const navigate = useNavigate();
  const token = localStorage.getItem('token');
  
  // Extraer rol del token
  const rolRaw = obtenerRolDesdeToken();

  const normalizeRoles = (r) => {
    if (!r) return [];
    const arr = Array.isArray(r) ? r : String(r).split(',').map((s) => s.trim());
    return arr.map((s) => String(s).toUpperCase().replace(/^ROLE_/, ''));
  };

  const roles = normalizeRoles(rolRaw);

  const manejarLogout = () => {
    localStorage.removeItem('token');
    navigate('/login');
  };

  const itemsAdmin = [
    { label: "Productos", icon: "pi pi-list", command: () => navigate('/productos') },
    { label: "Inventario", icon: "pi pi-warehouse", items: [
      { label: 'Bodegas', icon: 'pi pi-warehouse', command: () => navigate('/bodegas') },
      { label: 'Stock', icon: 'pi pi-box', command: () => navigate('/stock') },
      { label: 'Movimientos', icon: 'pi pi-arrow-right-arrow-left', command: () => navigate('/movimientos') },
      { label: 'Kardex', icon: 'pi pi-list', command: () => navigate('/kardex') },
    ]},
    { label: "Contabilidad", icon: "pi pi-book", items: [
      { label: 'Asientos', icon: 'pi pi-file', command: () => navigate('/asientos') },
    ]},
  ];

  const itemsOperador = [
    { label: "Productos", icon: "pi pi-list", command: () => navigate('/productos') },
    { label: "Inventario", icon: "pi pi-warehouse", items: [
      { label: 'Bodegas', icon: 'pi pi-warehouse', command: () => navigate('/bodegas') },
      { label: 'Stock', icon: 'pi pi-box', command: () => navigate('/stock') },
      { label: 'Movimientos', icon: 'pi pi-arrow-right-arrow-left', command: () => navigate('/movimientos') },
      { label: 'Kardex', icon: 'pi pi-list', command: () => navigate('/kardex') },
    ]},
  ];

  const isAdmin = roles.includes('ADMIN');
  const isOperador = roles.includes('OPERADOR');

  const items = isAdmin ? itemsAdmin : (isOperador ? itemsOperador : []);

  // No mostrar navbar si no hay token
  if (!token) {
    return null;
  }

  const end = (
    <Button
      label="Cerrar Sesión"
      icon="pi pi-sign-out"
      className="p-button-danger"
      onClick={manejarLogout}
    />
  );

  return (
    <div className="card no-print">
      <div className="flex items-center justify-between">
        <div style={{ flex: 1 }}>
          <Menubar model={items} end={end} />
        </div>
        <div className="pr-4 text-sm text-gray-600">
          {roles.length > 0 ? (
            <span>Roles: {roles.join(', ')}</span>
          ) : (
            <span className="text-red-500">Sin roles</span>
          )}
        </div>
      </div>
    </div>
  );
};

export default Navbar;
