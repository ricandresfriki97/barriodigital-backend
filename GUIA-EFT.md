# Guía del Examen Final (EFT DSY1107): despliegue y video de defensa

Todo en **AWS Academy**, sin Azure:

| Lo que pide la rúbrica | Lo que usamos |
|---|---|
| IDaaS (tenant, usuarios, OAuth 2.0/OIDC, JWT) | **Amazon Cognito** (User Pool = tenant, grupos = roles) |
| API Manager que valida el JWT | **Amazon API Gateway** (HTTP API + autorizador JWT) |
| Frontend en la nube | **AWS Amplify** (Angular) |
| Backend en la nube | **EC2** con Docker Compose |
| Base de datos cloud | **Amazon RDS PostgreSQL** |
| RabbitMQ: 2 nodos, 3 colas, DLQ, direct/topic, administrador | Docker Compose en la EC2 + `ms-barriodigital-rabbitadmin` |
| Kafka: 3 ZooKeeper, 3 brokers, 2 tópicos 3×3, Kafka UI, administrador | Docker Compose en la EC2 + `ms-barriodigital-kafkaadmin` |

---

## PARTE A: Desplegar (una sola vez, unos 60 a 90 minutos)

> Siempre: AWS Academy → Learner Lab → **Start Lab** → punto verde → clic en **AWS**.
> Arriba a la derecha de la consola, la región tiene que ser **N. Virginia (us-east-1)**.

### A1. Abrir CloudShell y subir los scripts
1. En la barra superior de la consola, haz clic en el ícono **`>_`** (CloudShell).
2. **Actions → Upload file** y sube los archivos de `deploy/aws/`: `01-cognito.sh`, `02-rds-y-ec2.sh`, `subir-codigo.sh`, `03-api-gateway.sh`, `mostrar-env.sh`, `token.sh` y `frontend-config.sh`.
3. Sube también **`barriodigital-eft-backend.zip`** (el código del backend).

### A2. Cognito (IDaaS)
```bash
bash 01-cognito.sh https://staging.d2k5qtndumat9h.amplifyapp.com
```
Crea el User Pool, el login (Hosted UI), la app cliente (Authorization Code + PKCE), los grupos ADMIN, FUNCIONARIO y VECINO, y 3 usuarios: `admin`, `funcionario` y `vecino`, todos con clave `Barrio2026!`.

### A3. RDS + EC2
En tu PC abre https://api.ipify.org y copia tu IP. Después, en CloudShell:
```bash
bash 02-rds-y-ec2.sh TU.IP.AQUI
```
Tarda entre 10 y 15 minutos (RDS es lento). Al final muestra el **.env** que va en la EC2. Copia ese bloque.

### A4. Levantar el backend en la EC2
1. En CloudShell sube el código a S3:
```bash
bash subir-codigo.sh
```
   Al final te muestra el comando para la EC2. Cópialo.
2. Consola → **EC2 → Instances → barriodigital-backend → Connect → EC2 Instance Connect → Connect**.
3. En la terminal que se abre:
```bash
aws s3 cp s3://barriodigital-codigo-XXXX/barriodigital-eft-backend.zip . && unzip -o barriodigital-eft-backend.zip && cd barriodigital-eft
nano .env          # pega el bloque del paso A3 · Ctrl+O, Enter, Ctrl+X
docker compose up -d --build
```
La primera vez tarda entre 10 y 15 minutos. Revisa con `docker compose ps -a`: todo tiene que estar **Up**, y `kafka-init` y `rabbitmq-cluster-init` en **Exited (0)**. Si algo queda en *Created*, repite `docker compose up -d`.

> Si dice "permission denied" con docker: escribe `exit`, vuelve a conectarte y repite.

### A5. API Gateway (API Manager)
De vuelta en CloudShell:
```bash
bash 03-api-gateway.sh
curl -i $(grep API_URL ~/barriodigital-aws.env | cut -d= -f2)/api/catalog      # sin token: 401
curl -s -H "Authorization: Bearer $(bash token.sh admin)" $(grep API_URL ~/barriodigital-aws.env | cut -d= -f2)/api/catalog   # con token: 200
```

### A6. Frontend
```bash
bash frontend-config.sh
```
Copia esos valores en `src/environments/environment.ts` del frontend y cambia `demoMode` a `false`. En tu PC:
```powershell
npx ng build
Compress-Archive -Path dist\frontend-barriodigital\browser\* -DestinationPath frontend-aws.zip -Force
```
En Amplify → `barriodigital-frontend` → **Deploy updates** → arrastra `frontend-aws.zip`.

### A7. Cuidar créditos y el día del video
- La EC2 y RDS **se detienen solas** cuando termina la sesión del Learner Lab (4 horas). Con **Start Lab** normalmente vuelven a arrancar; si no, inícialas a mano: EC2 → Instance state → **Start**, y RDS → Actions → **Start**.
- Al volver: espera 3 a 5 minutos, conéctate a la EC2 y ejecuta `cd barriodigital-eft && docker compose up -d`.
- **La IP pública de la EC2 cambia al reiniciar.** Si cambió, en CloudShell vuelve a apuntar el API Gateway:
```bash
source ~/barriodigital-aws.env
NEW_DNS=$(aws ec2 describe-instances --instance-ids $INSTANCE --query 'Reservations[0].Instances[0].PublicDnsName' --output text)
INTEG=$(aws apigatewayv2 get-integrations --api-id $API_ID --query 'Items[0].IntegrationId' --output text)
aws apigatewayv2 update-integration --api-id $API_ID --integration-id $INTEG --integration-uri "http://$NEW_DNS:8090/api/{proxy}"
sed -i "s/^EC2_DNS=.*/EC2_DNS=$NEW_DNS/" ~/barriodigital-aws.env
```
- Si tu IP de casa cambió y no abren Kafka UI ni RabbitMQ: en EC2 → Security Groups → `barriodigital-backend`, edita las reglas de entrada con tu IP nueva.

---

## PARTE B: Guion del video (máximo 21 minutos)

Antes de grabar, deja abiertas estas pestañas, en este orden:
1. Diapositiva con el diagrama (el del README)
2. Consola AWS: **API Gateway** → `barriodigital-api`
3. Consola AWS: **Cognito** → `barriodigital-usuarios`
4. Frontend: `https://staging.d2k5qtndumat9h.amplifyapp.com` (con DevTools → Network listo)
5. Postman: colección `BarrioDigital-EFT`, con `apiUrl` y los tokens cargados (`bash token.sh admin`, `vecino`, `funcionario`)
6. Consola AWS: **Amplify**, **EC2** y **RDS**
7. Terminal de la EC2 (Instance Connect) dentro de `barriodigital-eft`
8. RabbitMQ Management: `http://<EC2>:15672` (usuario `barrio`, clave en `.env`)
9. Kafka UI: `http://<EC2>:8080` (admin / barrio123)

### 0:00–1:00 · Presentación y arquitectura
**Muestra:** tu nombre, "BarrioDigital, Caso 4" y el diagrama.
**Di:** "Es una plataforma de trámites municipales. El vecino entra al frontend Angular en Amplify, se autentica con Cognito y obtiene un JWT. Cada llamada pasa por API Gateway, que valida el token y la envía al BFF en una EC2. Los microservicios guardan en RDS PostgreSQL, usan RabbitMQ para las notificaciones y Kafka para los eventos de negocio y la auditoría."

### 1:00–4:00 · API Manager (25%)
**Muestra en API Gateway:**
1. La lista de APIs: `barriodigital-api`, tipo **HTTP**, activa → *instancia creada*.
2. **Routes:** `ANY /api/{proxy+}` → **Integrations:** `HTTP_PROXY` hacia `http://<EC2>:8090/api/{proxy}` → *ruta relacionada con el backend*.
3. **Stages:** `$default` y la **Invoke URL**.
4. En el frontend, con DevTools → Network abierto, entra a "Trámites". Haz clic en la petición `.../api/requests/mine`: la URL es la de **execute-api**, con status 200.

**Di:** "API Gateway es la única puerta de entrada. El frontend usa esta URL base y nunca llama a la EC2 directo. La ruta `/api/{proxy+}` reenvía al BFF; por ejemplo, `GET /api/requests/mine` lo atiende el BFF, que llama a `ms-barriodigital-requests`."

### 4:00–8:00 · IDaaS, OAuth 2.0/OIDC y JWT (27%)
**Muestra en Cognito:**
1. User pool `barriodigital-usuarios` → **Users** (admin, funcionario, vecino) y **Groups** (ADMIN, FUNCIONARIO, VECINO) → *tenant y usuarios*.
2. **App clients** → `barriodigital-spa` → **Login pages**: Authorization code grant, scopes `openid email profile` y Callback URL `/callback` → *configuración OAuth/OIDC*.
3. En el frontend: **Iniciar sesión** → pantalla de Cognito → entra como `vecino` → vuelve al dashboard. En DevTools → Application → Session Storage se ve el `oidc.user` (**no muestres el token completo**).
4. En **API Gateway → Authorization**, el autorizador `cognito-jwt`, tipo JWT, con Issuer de Cognito y Audience = client id → *API Manager integrado con el IDaaS*.
5. En Postman: **1.1 sin token → 401**, **1.2 token inválido → 401**, **1.3 token válido → 200** y **1.5 vecino a auditoría → 403**.

**Di:** "Cognito **emite** el JWT con el flujo Authorization Code con PKCE. API Gateway **valida** firma, emisor, audiencia y expiración antes de dejar pasar la petición. Además el BFF lo vuelve a validar y aplica los roles: un vecino no puede ver la auditoría (403)."

### 8:00–10:30 · Despliegue en la nube (9%)
**Muestra:** Amplify (app con estado *Deployed*), EC2 (`barriodigital-backend` *Running*), RDS (`barriodigital-db` *Available*) y, en la terminal de la EC2, `docker compose ps`.
**Haz una operación real:** en el frontend, como vecino, **crea un trámite** y vuelve a la lista: aparece.
**Di:** "El frontend está en Amplify, el backend en EC2 con Docker Compose y los datos en RDS PostgreSQL. Esta operación viajó por API Gateway hasta el backend y se guardó en RDS."

### 10:30–13:30 · Clúster RabbitMQ de 2 nodos (7%)
**Muestra:**
1. `docker-compose.yml`: los servicios `rabbitmq1` y `rabbitmq2` (misma `RABBITMQ_ERLANG_COOKIE`) y `rabbitmq-cluster-init`.
2. En la terminal: `docker compose exec rabbitmq1 rabbitmqctl cluster_status` → *Running Nodes: rabbit@rabbitmq1, rabbit@rabbitmq2*.
3. Management UI → **Overview → Nodes**: los 2 nodos en verde. Postman **3.1**: `cluster` con los 2 nodos.

**Di:** "Los 2 nodos comparten la misma cookie de Erlang y rabbitmq2 se une al clúster de rabbitmq1. Las colas son *quorum*: se replican en los dos nodos. No son dos contenedores sueltos, sino un mismo clúster."

### 13:30–18:00 · Colas, DLQ y exchanges (17%)
**Muestra en Management → Queues:**
1. Las 3 colas `q.cmd.email`, `q.cmd.sms` y `q.evt.tramite`, cada una con **DLX** y **DLK** (columna *Features*), más sus 3 DLQ.
   - `q.cmd.email`: notificación por correo · `q.cmd.sms`: notificación por SMS · `q.evt.tramite`: eventos del trámite.
2. **Prueba de DLQ:** Postman **2.2** (email `error@barriodigital.test`). En la terminal:
   `docker compose logs -f ms-barriodigital-notify` → *NACK reintento 1/3, 2/3 → reintentos agotados → DLQ q.cmd.email.dlq → MENSAJE NO ENTREGADO (DLQ), Cola de origen: q.cmd.email, Motivo: rejected*.
   Después, en el navegador: `http://<EC2>:8083/api/dlq` → el mensaje registrado.
3. **Exchanges:** `cmd.direct` (direct: `email.send` → q.cmd.email, `sms.send` → q.cmd.sms), `evt.topic` (topic: `tramite.#` → q.evt.tramite) y `dlx.direct`.
4. **Administrador RabbitMQ:** Postman **3.5 a 3.14** (crear exchange, cola con DLQ y binding, validaciones 400/409/403, y eliminar).

**Di:** "Crear un trámite es asíncrono: la API responde de inmediato y las notificaciones viajan por RabbitMQ. El consumidor confirma con ACK manual; si falla, reintenta 3 veces y después hace NACK sin reencolar. RabbitMQ lo manda al dead letter exchange y queda en la DLQ, donde otro consumidor lo registra en el log. Direct enruta por clave exacta; topic, por patrón: `tramite.#` recibe `tramite.creado` y `tramite.estado.admitido`."

### 18:00–20:00 · Kafka y Kafka UI (15%)
**Muestra:**
1. Terminal: `docker compose ps | grep -E "kafka|zookeeper"` → 3 ZooKeeper, 3 brokers y kafka-ui.
2. Kafka UI → **Brokers** (3) → **Topics**:
   - `tramites-eventos`: **Partitions 3**, **Replication Factor 3**.
   - `tramites-auditoria`: **Partitions 3**, **Replication Factor 3**.
3. Si no se ve claro el RF:
   `docker compose exec kafka-1 kafka-topics --bootstrap-server kafka-1:9092 --describe --topic tramites-eventos`
4. Opcional, si sobra tiempo: Postman **4.7** (crear tópico con el administrador Kafka) y **5.3** (lag).

**Di:** "Kafka guarda el historial de eventos: el único productor es `ms-requests`, y el consumidor actualiza los reportes y la auditoría. Las particiones permiten leer en paralelo; las 3 réplicas hacen que, si se cae un broker, no se pierda nada. Son dos propiedades distintas."

### 20:00–21:00 · Cierre
**Di:** "Resumen: el usuario se autentica en Cognito y obtiene un JWT. El frontend llama a API Gateway, que valida el JWT antes del backend. El backend usa RabbitMQ con colas, exchanges y DLQ para los procesos asíncronos, y Kafka con tópicos de 3 particiones y 3 réplicas para los eventos, administrables desde Kafka UI. He mostrado la configuración y la evidencia de cada componente."

---

## Si algo falla
| Síntoma | Solución |
|---|---|
| El frontend dice "El backend rechazó tu sesión" | La EC2 está apagada o cambió su IP (ver A7). Revisa `docker compose ps` |
| 401 incluso con token | Token vencido (dura 60 min): vuelve a iniciar sesión o ejecuta `bash token.sh admin` |
| 503 "Service Unavailable" en API Gateway | El BFF no responde: `docker compose up -d` en la EC2 |
| Error de CORS en el navegador | La URL del frontend tiene que estar en el CORS de API Gateway (`03-api-gateway.sh` usa `FRONT_URL`) |
| Error de redirect en Cognito | La Callback URL tiene que ser exactamente `https://staging.d2k5qtndumat9h.amplifyapp.com/callback` |
| `notify` en *Restarting* | `docker compose logs ms-barriodigital-notify`. Si dice ACCESS_REFUSED, el volumen de RabbitMQ tiene otra clave |
