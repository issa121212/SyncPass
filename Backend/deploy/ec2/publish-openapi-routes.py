"""Publica solo las rutas de documentación; conserva la integración de negocio."""
import json
import subprocess
from pathlib import Path

API_ID = "yw4llkw0lb"
REGION = "us-east-1"
DESCRIPTION = "SyncPass public OpenAPI routes"


def aws(action, *args):
    result = subprocess.run(
        ["aws", "apigatewayv2", action, "--api-id", API_ID,
         "--region", REGION, "--output", "json", *args],
        check=True, text=True, capture_output=True,
    )
    return json.loads(result.stdout)


routes = aws("get-routes").get("Items", [])
integrations = aws("get-integrations").get("Items", [])
backup = Path.home() / "syncpass-gateway-before-openapi.json"
if not backup.exists():
    backup.write_text(json.dumps({"routes": routes, "integrations": integrations}, indent=2))
    backup.chmod(0o600)

matching = [i for i in integrations if i.get("Description") == DESCRIPTION]
if matching:
    integration = matching[0]
    assert integration["IntegrationUri"] == "https://18.211.37.221"
    assert integration.get("RequestParameters", {}).get("overwrite:path") == "$request.path"
else:
    integration = aws(
        "create-integration", "--integration-type", "HTTP_PROXY",
        "--integration-method", "ANY", "--integration-uri", "https://18.211.37.221",
        "--payload-format-version", "1.0", "--description", DESCRIPTION,
        "--request-parameters", json.dumps({"overwrite:path": "$request.path"}),
    )

target = "integrations/" + integration["IntegrationId"]
for key in ["GET /v3/api-docs", "GET /v3/api-docs/{proxy+}",
            "GET /swagger-ui/{proxy+}", "GET /swagger-ui.html"]:
    existing = next((r for r in routes if r["RouteKey"] == key), None)
    if existing:
        assert existing["Target"] == target, "Ruta existente requiere revisión"
    else:
        aws("create-route", "--route-key", key, "--target", target,
            "--authorization-type", "NONE")
    print("Ruta disponible:", key)
print("La ruta ANY /api/{proxy+} permanece intacta.")
