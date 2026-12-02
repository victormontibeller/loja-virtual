package com.loja.virtual.service;

import com.loja.virtual.dto.*;
import com.loja.virtual.exception.EntityNotFoundException;
import com.loja.virtual.exception.OperacaoException;
import com.loja.virtual.mapper.LojaMapper;
import com.loja.virtual.model.*;
import com.loja.virtual.model.enums.Status;
import com.loja.virtual.repository.*;
import jakarta.persistence.criteria.Predicate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogoService {
  private final ProdutoRepository produtos;
  private final FamiliaRepository familias;
  private final SkuRepository skus;
  private final AcessoService acesso;

  public Pagina<ProdutoView> produtos(
      String busca, Long familia, Modalidade modalidade, boolean disponivel, Pageable page) {
    return listar(busca, familia, page, false, skuPublico(modalidade, disponivel));
  }

  public Pagina<ProdutoView> produtosAdmin(String busca, Long familia, Pageable page) {
    acesso.admin();
    return listar(busca, familia, page, true, Specification.unrestricted());
  }

  private static Specification<Produto> skuPublico(Modalidade modalidade, boolean disponivel) {
    return (produto, query, cb) -> {
      var sub = query.subquery(Long.class);
      var sku = sub.from(Sku.class);
      var filtros = new ArrayList<Predicate>();
      filtros.add(cb.equal(sku.get("produto"), produto));
      filtros.add(cb.isTrue(sku.get("ativo")));
      if (modalidade != null) filtros.add(cb.equal(sku.get("modalidade"), modalidade));
      if (disponivel) {
        filtros.add(cb.gt(sku.get("limitePorPedido"), 0));
        filtros.add(cb.or(
            cb.and(cb.equal(sku.get("modalidade"), Modalidade.PRONTA_ENTREGA),
                cb.gt(sku.get("estoque"), sku.<Integer>get("reservado"))),
            cb.and(cb.equal(sku.get("modalidade"), Modalidade.ENCOMENDA),
                cb.gt(sku.get("limitePendentes"), sku.<Integer>get("pendentes")))));
      }
      sub.select(sku.get("id")).where(filtros.toArray(Predicate[]::new));
      return cb.and(cb.isTrue(produto.get("ativo")),
          cb.equal(produto.get("familia").get("status"), Status.ATIVO), cb.exists(sub));
    };
  }

  private Pagina<ProdutoView> listar(String busca, Long familia, Pageable page, boolean admin,
      Specification<Produto> visibilidade) {
    Specification<Produto> spec =
        (root, q, cb) -> {
          var p = new ArrayList<Predicate>();
          if (busca != null && !busca.isBlank())
            p.add(
                cb.like(
                    cb.lower(root.get("nome")),
                    "%" + busca.toLowerCase(Locale.ROOT).replace("%", "").replace("_", "") + "%"));
          if (familia != null) p.add(cb.equal(root.get("familia").get("id"), familia));
          return cb.and(p.toArray(Predicate[]::new));
        };
    var resultado = produtos.findAll(visibilidade.and(spec), pagina(page, Set.of("id", "nome")));
    if (resultado.hasContent()) {
      var ids = resultado.getContent().stream().map(Produto::getId).toList();
      produtos.carregarFamiliasEImagens(ids);
      produtos.carregarSkus(ids);
    }
    return Pagina.of(resultado.map(p -> LojaMapper.produto(p, admin)));
  }

  public static Pageable pagina(Pageable p, Set<String> allowed) {
    for (var o : p.getSort())
      if (!allowed.contains(o.getProperty()))
        throw OperacaoException.invalida("Campo de ordenação inválido.");
    var sort = p.getSort();
    if (sort.getOrderFor("id") == null) sort = sort.and(Sort.by("id"));
    return PageRequest.of(p.getPageNumber(), Math.min(p.getPageSize(), 100), sort);
  }

  public ProdutoView produtoAdmin(Long id) {
    acesso.admin();
    return LojaMapper.produto(
        produtos.findById(id).orElseThrow(EntityNotFoundException::new), true);
  }

  public FamiliaView familiaAdmin(Long id) {
    acesso.admin();
    return LojaMapper.familia(familias.findById(id).orElseThrow(EntityNotFoundException::new));
  }

  public ProdutoView produto(String slug) {
    return LojaMapper.produto(
        produtos
            .findBySlug(slug)
            .filter(p -> p.isAtivo() && p.getFamilia().getStatus() == Status.ATIVO)
            .orElseThrow(EntityNotFoundException::new),
        false);
  }

  public List<FamiliaView> familias(boolean admin) {
    if (admin) acesso.admin();
    return familias.findAll().stream()
        .filter(f -> admin || f.getStatus() == Status.ATIVO)
        .map(LojaMapper::familia)
        .toList();
  }

  @Transactional
  public FamiliaView familia(Long id, FamiliaInput d) {
    acesso.admin();
    var f =
        id == null
            ? new Familia()
            : familias.findById(id).orElseThrow(EntityNotFoundException::new);
    f.setCodigo(d.codigo());
    f.setDescricao(d.descricao());
    f.setStatus(d.ativo() ? Status.ATIVO : Status.INATIVO);
    return LojaMapper.familia(familias.save(f));
  }

  @Transactional
  public ProdutoView salvar(Long id, ProdutoInput d) {
    acesso.admin();
    var p =
        id == null
            ? new Produto()
            : produtos.findById(id).orElseThrow(EntityNotFoundException::new);
    validarVersao(id, d.versao(), p.getVersao());
    p.setCodigo(d.codigo());
    p.setSlug(d.slug());
    p.setNome(d.nome());
    p.setDescricao(d.descricao());
    p.setCuidados(d.cuidados());
    p.setAcabamento(d.acabamento());
    p.setAtivo(d.ativo());
    p.setFamilia(familias.findById(d.familiaId()).orElseThrow(EntityNotFoundException::new));
    p.getImagens().clear();
    p.getImagens().addAll(d.imagens());
    produtos.save(p);
    var ids = new HashSet<Long>();
    for (var input : d.skus())
      if (input.id() != null && !ids.add(input.id()))
        throw OperacaoException.invalida(
            "O mesmo SKU não pode aparecer mais de uma vez no produto.");
    // Lock all existing SKUs in stable order; omitted SKUs are deactivated, never deleted.
    var existing = new HashMap<Long, Sku>();
    p.getSkus().stream()
        .map(Sku::getId)
        .sorted()
        .forEach(
            sid ->
                existing.put(
                    sid,
                    skus.bloquear(sid)
                        .orElseThrow(
                            () ->
                                new IllegalStateException("SKU persistido do produto ausente."))));
    existing.values().forEach(s -> s.setAtivo(false));
    for (var x : d.skus()) {
      Sku s = x.id() == null ? new Sku() : existing.get(x.id());
      if (s == null) throw new EntityNotFoundException();
      validarVersao(x.id(), x.versao(), s.getVersao());
      if (s.getId() != null && s.getModalidade() != x.modalidade())
        throw OperacaoException.invalida("A modalidade de um SKU existente não pode ser alterada.");
      if (x.estoque() < s.getReservado() || x.limitePendentes() < s.getPendentes())
        throw OperacaoException.conflito(
            "RESERVAS_ATIVAS", "O limite não pode ser menor que as reservas existentes.");
      if (x.modalidade() == Modalidade.ENCOMENDA
          && (x.prazoProducao() < 1 || x.limitePendentes() < 1))
        throw OperacaoException.invalida(
            "Encomendas exigem prazo de produção e limite de unidades pendentes maiores que zero.");
      s.setProduto(p);
      s.setCodigo(x.codigo());
      s.setMaterial(x.material());
      s.setCor(x.cor());
      s.setTamanho(x.tamanho());
      s.setPreco(x.preco());
      s.setModalidade(x.modalidade());
      s.setAtivo(x.ativo());
      s.setEstoque(x.estoque());
      s.setLimitePendentes(x.limitePendentes());
      s.setLimitePorPedido(x.limitePorPedido());
      s.setPrazoProducao(x.prazoProducao());
      s.setPesoGramas(x.pesoGramas());
      s.setComprimentoCm(x.comprimentoCm());
      s.setLarguraCm(x.larguraCm());
      s.setAlturaCm(x.alturaCm());
      atualizarFicha(s, x);
      if (s.getId() == null) p.getSkus().add(s);
      skus.save(s);
    }
    produtos.flush();
    return LojaMapper.produto(p, true);
  }

  private static void atualizarFicha(Sku sku, SkuInput input) {
    boolean semMedidas = input.comprimentoPecaCm() == null && input.larguraPecaCm() == null
        && input.alturaPecaCm() == null;
    // Um cliente anterior à ficha por variação envia somente os dados de embalagem.
    if (semMedidas && input.imagens() == null) return;
    if (!semMedidas && (input.comprimentoPecaCm() == null || input.larguraPecaCm() == null
        || input.alturaPecaCm() == null))
      throw OperacaoException.invalida("Informe juntas as três medidas da peça ou deixe todas em branco.");
    if (input.imagens() != null) {
      if (new HashSet<>(input.imagens()).size() != input.imagens().size())
        throw OperacaoException.invalida("Não repita imagens na galeria da opção.");
      sku.setImagens(new ArrayList<>(input.imagens()));
    }
    sku.setComprimentoPecaCm(input.comprimentoPecaCm());
    sku.setLarguraPecaCm(input.larguraPecaCm());
    sku.setAlturaPecaCm(input.alturaPecaCm());
  }

  private static void validarVersao(Long id, Long esperada, long atual) {
    if (id == null) {
      if (esperada != null)
        throw OperacaoException.invalida("Não informe versão na criação do recurso.");
      return;
    }
    if (esperada == null || esperada < 0)
      throw OperacaoException.invalida("Informe a versão atual do recurso para editar.");
    if (esperada != atual)
      throw OperacaoException.conflito(
          "EDICAO_DESATUALIZADA", "O produto ou seu estoque mudou. Recarregue antes de editar.");
  }

  @Transactional
  public SkuView estoque(Long id, EstoqueInput d) {
    acesso.admin();
    var s = skus.bloquear(id).orElseThrow(EntityNotFoundException::new);
    validarVersao(id, d.versao(), s.getVersao());
    if (d.estoque() < s.getReservado())
      throw OperacaoException.invalida("O estoque não pode ser menor que as reservas existentes.");
    s.setEstoque(d.estoque());
    skus.flush();
    return LojaMapper.sku(s);
  }
}
