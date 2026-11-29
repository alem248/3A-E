from django.conf import settings
from django.core.exceptions import ImproperlyConfigured
import httpx


class JavaApiError(Exception):
    """The Spring API could not provide a valid response."""


class JavaClimateApi:
    """HTTP adapter; Java remains the system of record for climate data."""

    def __init__(self, client=None):
        self.client = client or httpx.Client(
            base_url=settings.JAVA_API_BASE_URL,
            timeout=settings.JAVA_API_TIMEOUT_SECONDS,
            headers={"Accept": "application/json"},
        )

    def zones(self):
        return self._get_json("/api/zonas")

    def weather(self):
        return self._get_json("/api/weather")

    def rules(self):
        return self._get_json("/api/reglas")

    def history(self, zone_id, start=None, end=None, cookie=None):
        path = settings.JAVA_API_HISTORY_PATH.format(zone_id=zone_id)
        params = {key: value for key, value in {"desde": start, "hasta": end}.items() if value}
        payload = self._get_json(path, params=params, cookie=cookie)
        if not isinstance(payload, dict) or not isinstance(payload.get("puntos"), list):
            raise JavaApiError("La API devolvió un historial con formato inválido.")
        return payload

    def trend(self, zone_id, cookie=None):
        path = settings.JAVA_API_TREND_HISTORY_PATH.format(zone_id=zone_id)
        payload = self._get_json(path, cookie=cookie)
        if not isinstance(payload, dict) or not isinstance(payload.get("puntos"), list):
            raise JavaApiError("La API devolvió un historial con formato inválido.")
        return payload

    def _get_json(self, path, params=None, cookie=None):
        # Las rutas /api/v1/admin/** exigen la sesion ADMIN de Spring: se reenvia la
        # cookie del administrador igual que en spring_admin. Las lecturas publicas no la usan.
        headers = {"Cookie": cookie} if cookie else None
        try:
            response = self.client.get(path, params=params, headers=headers)
            response.raise_for_status()
            return response.json()
        except (httpx.HTTPError, ValueError) as exc:
            raise JavaApiError("No se pudo consultar el servicio climático.") from exc


def get_climate_api():
    if not settings.JAVA_API_BASE_URL:
        raise ImproperlyConfigured("Configura JAVA_API_BASE_URL para conectar Django con Spring.")
    return JavaClimateApi()


