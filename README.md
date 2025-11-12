# Open Tech Quest - Credentials Service

A Quarkus-based backend application that serves team credentials from a Kubernetes ConfigMap.

## Project Structure

```
.
├── src/
│   ├── main/
│   │   ├── java/com/opentechquest/
│   │   │   └── CredentialsResource.java    # REST endpoint for team credentials
│   │   └── resources/
│   │       ├── META-INF/resources/        # Frontend static files
│   │       │   ├── index.html
│   │       │   ├── script.js
│   │       │   ├── styles.css
│   │       │   └── banner.png
│   │       ├── application.properties     # Quarkus configuration
│   │       └── application.yaml           # Example local config
├── configmap-example.yaml                 # Kubernetes ConfigMap example
└── pom.xml                                # Maven project file
```

## Features

- **REST API**: Provides team credentials via `/api/team/{teamId}` endpoint
- **Frontend**: Serves a web interface for retrieving team credentials
- **ConfigMap Integration**: Reads team credentials from Kubernetes ConfigMap
- **Static Resources**: Serves HTML, CSS, and JavaScript files
- **OpenShift Integration**: Automatic container image building and deployment to OpenShift
- **Health Checks**: Built-in readiness and liveness probes

## Building and Running

### Prerequisites

- Java 17 or higher
- Maven 3.8+

### Local Development

1. **Build the project:**
   ```bash
   mvn clean install
   ```

2. **Run the application:**
   ```bash
   mvn quarkus:dev
   ```

3. **Access the application:**
   - Frontend: http://localhost:8080/
   - API: http://localhost:8080/api/team/1

### Configuration

For local development, you can configure team credentials in `src/main/resources/application.yaml` or `application.properties`.

The configuration format uses flat keys:
```
team.credentials.team01.url=https://challenge-01.opentechquest.lan
team.credentials.team01.username=user_team01
team.credentials.team01.password=P@ssw0rd_01!
```

## OpenShift Deployment (Automatic)

The Quarkus OpenShift extension can automatically build container images and deploy to OpenShift without manually creating Kubernetes manifests.

### Prerequisites

1. **Login to OpenShift:**
   ```bash
   oc login <your-openshift-cluster-url>
   ```

2. **Create/Select a namespace:**
   ```bash
   oc new-project credentials-service
   # or use existing namespace
   oc project <your-namespace>
   ```

3. **Create the ConfigMap:**
   ```bash
   # Use the full ConfigMap with all 50 teams
   oc apply -f configmap-full.yaml
   
   # Or use the example ConfigMap (only teams 1-10)
   oc apply -f configmap-example.yaml
   ```

### Deploy to OpenShift

1. **Set the namespace (optional, defaults to 'default'):**
   ```bash
   export OPENSHIFT_NAMESPACE=credentials-service
   ```

2. **Build and deploy in one command:**
   ```bash
   mvn clean package -Dquarkus.kubernetes.deploy=true
   ```

   This command will:
   - Build the Quarkus application
   - Build a container image using Jib (no Docker daemon needed)
   - Push the image to OpenShift's internal registry
   - Generate OpenShift manifests (Deployment, Service, Route)
   - Deploy everything to your OpenShift namespace

3. **Alternative: Build image and deploy separately:**
   ```bash
   # Build and push image only
   mvn clean package -Dquarkus.container-image.push=true
   
   # Deploy manifests only (after image is built)
   mvn clean package -Dquarkus.kubernetes.deploy=true -Dquarkus.container-image.build=false
   ```

4. **View the deployment:**
   ```bash
   # Get the route URL
   oc get route credentials-service
   
   # View pods
   oc get pods
   
   # View logs
   oc logs -f deployment/credentials-service
   ```

### Configuration

The OpenShift configuration is in `src/main/resources/application.properties`. Key settings:

- **Container Image**: Built using OpenShift S2I (Source-to-Image)
- **Registry**: Uses OpenShift's internal image registry
- **Route**: Automatically exposed with a public URL
- **TLS**: Route configured with edge termination (TLS terminated at router)
- **ConfigMap**: Automatically references `team-credentials-config`
- **Health Checks**: Readiness and liveness probes configured
- **Resources**: CPU and memory limits/requests set

### Generate Manifests Without Deploying

If you want to review or customize the generated manifests before deploying:

```bash
# Generate manifests only (no build, no deploy)
mvn clean package -Dquarkus.kubernetes.deploy=false

# Manifests will be in target/kubernetes/openshift.yml
# Review and apply manually if needed
oc apply -f target/kubernetes/openshift.yml
```

### Customizing Deployment

You can override settings via Maven properties:

```bash
# Deploy to specific namespace
mvn clean package -Dquarkus.kubernetes.deploy=true \
  -Dquarkus.openshift.namespace=my-namespace

# Use Docker instead of Jib
mvn clean package -Dquarkus.kubernetes.deploy=true \
  -Dquarkus.container-image.builder=docker

# Deploy without exposing route
mvn clean package -Dquarkus.kubernetes.deploy=true \
  -Dquarkus.openshift.route.expose=false

# Change TLS termination type
mvn clean package -Dquarkus.kubernetes.deploy=true \
  -Dquarkus.openshift.route.tls.termination=passthrough
```

## Kubernetes Deployment (Manual)

### 1. Create the ConfigMap

Create a ConfigMap with team credentials:

```bash
# Use the full ConfigMap with all 50 teams
kubectl apply -f configmap-full.yaml

# Or use the example ConfigMap (only teams 1-10)
kubectl apply -f configmap-example.yaml
```

Or create it manually:
```bash
kubectl create configmap team-credentials-config \
  --from-literal=team.credentials.team01.url=https://challenge-01.opentechquest.lan \
  --from-literal=team.credentials.team01.username=user_team01 \
  --from-literal=team.credentials.team01.password=P@ssw0rd_01!
```

### 2. Deploy the Application

Create a deployment that references the ConfigMap:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: credentials-service
spec:
  replicas: 1
  selector:
    matchLabels:
      app: credentials-service
  template:
    metadata:
      labels:
        app: credentials-service
    spec:
      containers:
      - name: credentials-service
        image: your-registry/credentials-service:1.0.0
        ports:
        - containerPort: 8080
        envFrom:
        - configMapRef:
            name: team-credentials-config
```

**Note:** When using `envFrom` with a ConfigMap, Kubernetes converts keys with dots to environment variables with underscores (e.g., `team.credentials.team01.url` becomes `TEAM_CREDENTIALS_TEAM01_URL`). Quarkus MicroProfile Config automatically maps these back to property names with dots, so the application will correctly read `team.credentials.team01.url` from the environment variable `TEAM_CREDENTIALS_TEAM01_URL`.

### 3. Expose the Service

```yaml
apiVersion: v1
kind: Service
metadata:
  name: credentials-service
spec:
  selector:
    app: credentials-service
  ports:
  - port: 80
    targetPort: 8080
  type: LoadBalancer
```

## API Endpoints

### GET /api/team/{teamId}

Retrieves credentials for a specific team.

**Parameters:**
- `teamId` (path): Team number (1-50) or team ID (e.g., "team01")

**Response:**
```json
{
  "url": "https://challenge-01.opentechquest.lan",
  "username": "user_team01",
  "password": "P@ssw0rd_01!"
}
```

**Error Responses:**
- `400 Bad Request`: Invalid team ID format
- `404 Not Found`: Team credentials not found

## Frontend

The frontend is served as static resources and can be accessed at the root path (`/`). It provides a user interface for entering a team number and retrieving credentials.

## Development Notes

- The application uses MicroProfile Config to read configuration values
- In Kubernetes, ConfigMap values are automatically available as environment variables
- Team IDs are normalized (e.g., "1" becomes "team01", "23" becomes "team23")
- The frontend makes API calls to `/api/team/{teamNumber}` to fetch credentials

