import httpx
from django.test import SimpleTestCase, override_settings

from clima_admin.services import JavaClimateApi


@override_settings(JAVA_API_HISTORY_PATH="/api/v1/admin/zonas/{zone_id}/historial",
                   JAVA_API_TREND_HISTORY_PATH="/api/v1/admin/zonas/{zone_id}/ultimas-lecturas")
class JavaClimateApiCookieTests(SimpleTestCase):
    """El historial administrativo exige la sesion ADMIN de Spring."""

    def _api(self, vistos):
        def responder(request):
            vistos.append(request)
            return httpx.Response(200, json={"puntos": []})
        return JavaClimateApi(client=httpx.Client(base_url="http://spring.test",
                                                  transport=httpx.MockTransport(responder)))

    def test_history_reenvia_la_cookie_del_administrador(self):
        vistos = []
        self._api(vistos).history("1", "2026-01-01", "2026-01-31", cookie="JSESSIONID=abc")
        self.assertEqual(vistos[0].headers.get("Cookie"), "JSESSIONID=abc")
        self.assertEqual(vistos[0].url.path, "/api/v1/admin/zonas/1/historial")

    def test_trend_reenvia_la_cookie_del_administrador(self):
        vistos = []
        self._api(vistos).trend("2", cookie="JSESSIONID=xyz")
        self.assertEqual(vistos[0].headers.get("Cookie"), "JSESSIONID=xyz")

    def test_lecturas_publicas_no_envian_cookie(self):
        vistos = []
        api = self._api(vistos)
        api._get_json("/api/zonas")
        self.assertIsNone(vistos[0].headers.get("Cookie"))
