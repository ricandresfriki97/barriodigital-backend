-- Datos iniciales del catálogo. ON CONFLICT DO NOTHING = "inserta solo si no existe":
-- el servicio se puede reiniciar las veces que sea sin error de clave duplicada.
INSERT INTO TIPOS_TRAMITE (ID, NOMBRE, DESCRIPCION, CUPO_DIARIO, CUPO_DISPONIBLE) VALUES (1, 'Permiso de circulación vecinal', 'Autorización para eventos o ferias en la vía pública', 10, 10) ON CONFLICT (ID) DO NOTHING;
INSERT INTO TIPOS_TRAMITE (ID, NOMBRE, DESCRIPCION, CUPO_DIARIO, CUPO_DISPONIBLE) VALUES (2, 'Certificado de residencia', 'Certifica domicilio dentro de la comuna', 20, 20) ON CONFLICT (ID) DO NOTHING;
INSERT INTO TIPOS_TRAMITE (ID, NOMBRE, DESCRIPCION, CUPO_DIARIO, CUPO_DISPONIBLE) VALUES (3, 'Poda de árbol municipal', 'Solicitud de poda o retiro de árbol en espacio público', 5, 5) ON CONFLICT (ID) DO NOTHING;
