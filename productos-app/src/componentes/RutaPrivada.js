import React from "react";
import { Navigate } from "react-router-dom";
import { jwtDecode } from "jwt-decode"; // Named import en lugar de default

const RutaPrivada = ({ children, rolesPermitidos = [] }) => {
  const token = localStorage.getItem("token");

  if (!token) {
    // Si no hay token, redirige al login
    return <Navigate to="/login" replace />;
  }

  try {
    // Decodifica el token
    const decodedToken = jwtDecode(token);
    let roles = decodedToken.roles || [];
    
    // Normalizar roles: puede venir como string "ADMIN,OPERADOR" o array
    if (typeof roles === 'string') {
      roles = roles.split(',').map(r => r.trim());
    }
    
    // Limpiar prefijo ROLE_ si existe
    roles = roles.map(rol => rol.replace(/^ROLE_/, '').toUpperCase());

    // Verifica si el usuario tiene un rol permitido
    const tieneAcceso = rolesPermitidos.length === 0 || 
                        roles.some((rol) => rolesPermitidos.includes(rol));

    if (!tieneAcceso) {
      // Si no tiene acceso, redirige al login
      console.warn('Acceso denegado. Roles del usuario:', roles, 'Roles permitidos:', rolesPermitidos);
      return <Navigate to="/login" replace />;
    }
  } catch (error) {
    console.error("Error al decodificar el token:", error);
    // Si el token es inválido, redirige al login
    return <Navigate to="/login" replace />;
  }

  // Si el token es válido y el usuario tiene acceso, muestra el contenido
  return children;
};

export default RutaPrivada;