# Productos App - Frontend

Dependencias añadidas para el módulo de inventario:
- @reduxjs/toolkit, react-redux (RTK + RTK Query)
- react-hook-form, @hookform/resolvers, zod

Pasos rápidos para instalar y correr en desarrollo (cmd.exe):

```bat
cd /d C:\Users\migue\Documents\ERP\productos-app
npm install
npm start
```

Endpoints RTK Query configurados: `/api/inventario/*` apuntando por defecto a `http://localhost:8080`.

Notas:
- Formularios usan react-hook-form con validación Zod y mensajes en español.
- DataTable con PrimeReact y export CSV básico.
