"""Exercise the platform through its public gateway using fictional data."""
import json
import os
import time
from urllib.error import HTTPError
from urllib.request import Request, urlopen

BASE = os.getenv("BANK_API_URL", "http://127.0.0.1:18080") + "/api"


def request(path, method="GET", body=None, status=200):
    data = json.dumps(body).encode() if body is not None else None
    req = Request(BASE + path, data=data, method=method,
                  headers={"Content-Type": "application/json", "Accept": "application/json"})
    try:
        response = urlopen(req, timeout=20)
    except HTTPError as error:
        response = error
    with response:
        raw = response.read()
        assert response.code == status, (method, path, response.code, raw.decode(errors="replace"))
        return json.loads(raw) if raw else None


def wait_for(check, seconds=150):
    end = time.monotonic() + seconds
    last = None
    while time.monotonic() < end:
        try:
            result = check()
            if result:
                return result
        except (AssertionError, OSError) as error:
            last = error
        time.sleep(2)
    raise AssertionError(f"Condition non atteinte : {last}")


def main():
    wait_for(lambda: isinstance(request("/beneficiaires"), list), seconds=480)
    wait_for(lambda: isinstance(request("/virements"), list), seconds=480)
    personne = dict(nom="Demo", prenom="Nora", rib="000000000000000000000098", type="PHYSIQUE")
    wait_for(lambda: request("/beneficiaires", "POST", dict(personne, rib="000000000000000000000099"), 422))
    beneficiaire = request("/beneficiaires", "POST", personne, 202)["id"]
    wait_for(lambda: request(f"/beneficiaires/{beneficiaire}")["nom"] == personne["nom"])
    print("Bénéficiaire validé, RIB invalide refusé et projection lisible.", flush=True)

    virement = dict(beneficiaireId=beneficiaire, ribCompteDebite="000000000000000000000010",
                    montant=150, description="Virement de démonstration", type="NORMAL")
    wait_for(lambda: "100 DH" in request("/virements", "POST", dict(virement, montant=100), 422).get("message", ""))
    assert "Solde insuffisant" in request("/virements", "POST", dict(virement, montant=251), 422).get("message", "")
    identifiant = request("/virements", "POST", virement, 202)["id"]
    path = f"/virements/{identifiant}"
    wait_for(lambda: request(path)["etat"] == "PENDING")
    request(path + "/etat", "PATCH", {"etat": "EXECUTED"}, 202)
    wait_for(lambda: request(path)["etat"] == "EXECUTED")
    request(path + "/etat", "PATCH", {"etat": "CANCELED"}, 409)
    print("Montant, solde et transitions vérifiés.", flush=True)

    chat = wait_for(lambda: request("/chat", "POST", {"question": "Liste mes bénéficiaires et virements"}))
    assert set(chat["outils"]) == {"lister_beneficiaires", "lister_virements"}, chat
    assert chat["reponse"].strip()
    request("/mcp", "POST", {"jsonrpc": "2.0", "method": "tools/list", "id": 1}, 404)
    print("Le chatbot a utilisé les deux outils MCP internes.", flush=True)


if __name__ == "__main__":
    main()
