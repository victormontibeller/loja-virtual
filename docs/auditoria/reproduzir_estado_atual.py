"""Reproduz o estado vulnerável de 08/10/2026, não testa correções.

Usar exclusivamente na instância descartável H2/test descrita na revisão,
em 127.0.0.1:18081, com banco novo. Cria, altera e remove dados fictícios.
Não executar contra uma instância com dados reais ou incluir no CI.
Tokens e senha gerados nesta execução não são gravados na captura.
"""

import json
import secrets
import urllib.request
import urllib.error
from pathlib import Path

BASE = 'http://127.0.0.1:18081/api'
out = []
tag = secrets.token_hex(4)
password = secrets.token_urlsafe(18)

def req(method, path, data=None, token=None):
    headers = {'Content-Type': 'application/json'}
    if token:
        headers['Authorization'] = 'Bearer ' + token
    request = urllib.request.Request(BASE + path, data=None if data is None else json.dumps(data).encode(), headers=headers, method=method)
    try:
        response = urllib.request.urlopen(request, timeout=15)
    except urllib.error.HTTPError as exc:
        response = exc
    raw = response.read().decode()
    try:
        body = json.loads(raw)
    except ValueError:
        body = raw
    return response.status, body, dict(response.headers)

def record(name, response, detail=None):
    status, body, headers = response
    entry = {'cenario': name, 'http': status, 'resultado': body if detail is None else detail(body)}
    out.append(entry)
    print(json.dumps(entry, ensure_ascii=False))
    return body

def create(path, data, token):
    response = req('POST', path, data, token)
    assert response[0] == 201, (path, response)
    return response[1]

s, account, _ = req('POST', '/auth/register', {'username': 'auditor-' + tag, 'password': password})
assert s == 200, (s, account)
token = account['accessToken']
out.append({'cenario': 'Cadastro público sem cliente', 'http': s, 'resultado': {'role': account['role'], 'clienteId': account['clienteId']}})
record('POST sem token', req('POST', '/familias', {}))
record('POST com token inválido', req('POST', '/familias', {}, 'invalido'))
record('Catálogo vazio', req('GET', '/produtos'))

def customer(name, cpf):
    return {'nome': name, 'cpfCnpj': cpf, 'email': tag + '@example.invalid', 'telefone': '11999999999', 'dataNascimento': '1990-01-01', 'status': 'ATIVO'}

ca_data = customer('Cliente Ficticio A', '11144477735')
cb_data = customer('Cliente Ficticio B', '52998224725')
ca = create('/clientes', ca_data, token)
cb = create('/clientes', cb_data, token)

def address(cid):
    return {'logradouro': 'Rua de Teste', 'numero': '10', 'bairro': 'Centro', 'cidade': 'Sao Paulo', 'estado': 'SP', 'cep': '01001-000', 'status': 'ATIVO', 'tipo': 'ENTREGA', 'clienteId': cid}

ea = create('/enderecos', address(ca['id']), token)
eb = create('/enderecos', address(cb['id']), token)
family = record('USER cria família', req('POST', '/familias', {'codigo': tag, 'descricao': 'Pecas de teste', 'status': 'ATIVO', 'campoDesconhecido': True}, token))
product_data = {'codigo': tag, 'descricao': 'Peca de teste', 'preco': 50, 'status': 'INATIVO', 'familiaId': family['id']}
product = record('USER cria produto inativo', req('POST', '/produtos', product_data, token))
record('GET clientes anônimo', req('GET', '/clientes'), lambda b: {'totalElements': b.get('totalElements'), 'camposCliente': list(b.get('content', [{}])[0])})
record('GET endereços anônimo', req('GET', '/enderecos'), lambda b: {'totalElements': b.get('totalElements')})
record('GET produto inativo anônimo', req('GET', '/produtos/' + str(product['id'])))
record('Registro anônimo vincula cliente existente', req('POST', '/auth/register', {'username': 'claim-' + tag, 'password': password, 'clienteId': ca['id']}), lambda b: {k: b.get(k) for k in ['role', 'clienteId']})

def order():
    return create('/pedidos', {'clienteId': ca['id'], 'enderecoEntregaId': eb['id'], 'itens': [{'produtoId': product['id'], 'quantidade': 2, 'precoUnitario': 0.01}], 'valorTotal': 0.02}, token)

po = order()
out.append({'cenario': 'Pedido usa endereço de outro cliente e produto inativo; preço enviado 0.01', 'http': 201, 'resultado': po})
record('GET pedido anônimo', req('GET', '/pedidos/' + str(po['id'])))
pay_response = req('POST', '/pagamentos', {'pedidoId': po['id'], 'formaPagamento': 'PIX'}, token)
record('USER aprova PIX sem operadora', pay_response)
location = pay_response[2].get('Location')
if location:
    record('GET Location de pagamento', req('GET', location.removeprefix(BASE)))
record('USER estorna sem operadora', req('PATCH', '/pagamentos/pedido/' + str(po['id']) + '/estornar', token=token))

po2 = order()
record('USER confirma pedido sem pagamento', req('PATCH', '/pedidos/' + str(po2['id']) + '/status?status=CONFIRMADO', token=token))
record('USER envia pedido', req('PATCH', '/pedidos/' + str(po2['id']) + '/status?status=ENVIADO', token=token))
record('Cancelamento ignora regra ENVIADO', req('PATCH', '/pedidos/' + str(po2['id']) + '/cancelar', token=token))

po3 = order()
req('PATCH', '/pedidos/' + str(po3['id']) + '/status?status=CONFIRMADO', token=token)
req('PATCH', '/pedidos/' + str(po3['id']) + '/status?status=ENVIADO', token=token)
req('PATCH', '/pedidos/' + str(po3['id']) + '/status?status=ENTREGUE', token=token)
record('Pagamento tardio em pedido entregue', req('POST', '/pagamentos', {'pedidoId': po3['id'], 'formaPagamento': 'PIX'}, token))
record('Estado após pagamento tardio', req('GET', '/pedidos/' + str(po3['id'])), lambda b: {'statusPedido': b.get('statusPedido')})

record('Atualiza cliente sem endereços', req('PUT', '/clientes/' + str(ca['id']), ca_data, token), lambda b: {'enderecos': b.get('enderecos')})
record('Endereço anterior após atualizar cliente', req('GET', '/enderecos/' + str(ea['id'])))

eb_payload = dict(address(cb['id']), id=eb['id'], logradouro='Rua Substituida')
record('POST com ID de endereço existente', req('POST', '/enderecos', eb_payload, token))
record('Endereço após POST com ID existente', req('GET', '/enderecos/' + str(eb['id'])))
record('Itens com null', req('POST', '/pedidos', {'clienteId': ca['id'], 'enderecoEntregaId': eb['id'], 'itens': [None]}, token))
record('GET pagamento anônimo', req('GET', '/pagamentos/pedido/' + str(po3['id'])))
record('DELETE USER', req('DELETE', '/produtos/' + str(product['id']), token=token))
record('CPF duplicado mantém erro seguro', req('POST', '/clientes', ca_data, token))
spec = req('GET', '/v3/api-docs')
record('OpenAPI ItemPedidoDTO', spec, lambda b: b.get('components', {}).get('schemas', {}).get('ItemPedidoDTO'))
Path('/private/tmp/loja-audit-results.json').write_text(json.dumps(out, ensure_ascii=False, indent=2))
