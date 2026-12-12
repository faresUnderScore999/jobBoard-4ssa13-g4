# Resource Service - AutismCare

Java 25, Spring Boot 4.0.0, Spring Cloud 2025.1.0, MongoDB, Eureka.

## Demarrage (Windows)
1. Installer JDK 25 et configurer JAVA_HOME.
2. Demarrer MongoDB (27017) et eureka-server (8761 par defaut).
3. Executer `mvnw.cmd clean verify`, puis `mvnw.cmd spring-boot:run`.
4. Integrer la route de `integration/gateway-route.yml` dans le gateway existant (Spring Cloud Gateway WebFlux 5). Ne pas remplacer les autres routes ni les filtres de securite. Si le gateway utilise une autre version ou MVC, adapter le prefixe de configuration.
5. Demarrer le gateway (8085 selon le dashboard Eureka fourni).

Variables: SERVER_PORT (8086), MONGODB_URI, EUREKA_URL.
Swagger direct: http://localhost:8086/swagger-ui/index.html
Verification: http://localhost:8086/actuator/health ; http://localhost:8085/api/resources ; /api/categories ; /api/tags.
Les routes conservent le prefixe /api (pas de StripPrefix).

## Limites de verification
Configuration YAML et XML verifiee statiquement. Compilation et tests non executes : JDK 21 uniquement et telechargement Maven impossible. Le gateway du groupe ne fait pas partie de cette archive. Le routage categories a ete observe en HTTP 200 dans Postman avant cette correction. Swagger reste a tester. La suppression de categories/tags references reste a traiter selon la politique du groupe.
