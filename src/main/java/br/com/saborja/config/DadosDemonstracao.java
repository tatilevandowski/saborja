package br.com.saborja.config;

import br.com.saborja.domain.enums.FormaPagamento;
import br.com.saborja.domain.enums.Perfil;
import br.com.saborja.domain.enums.StatusPedido;
import br.com.saborja.domain.enums.TipoVeiculo;
import br.com.saborja.domain.model.*;
import br.com.saborja.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Carrega dados de exemplo no perfil de desenvolvimento (saborja.dados-demo=true).
 * Todas as contas usam a senha "senha123".
 */
@Component
@ConditionalOnProperty(name = "saborja.dados-demo", havingValue = "true")
public class DadosDemonstracao implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracao.class);
    public static final String SENHA_PADRAO = "senha123";

    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final RestauranteRepository restaurantes;
    private final EntregadorRepository entregadores;
    private final PedidoRepository pedidos;
    private final AvaliacaoRepository avaliacoes;
    private final PasswordEncoder encoder;

    public DadosDemonstracao(UsuarioRepository usuarios, CategoriaRepository categorias,
                             RestauranteRepository restaurantes, EntregadorRepository entregadores,
                             PedidoRepository pedidos, AvaliacaoRepository avaliacoes, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.restaurantes = restaurantes;
        this.entregadores = entregadores;
        this.pedidos = pedidos;
        this.avaliacoes = avaliacoes;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarios.count() > 0) {
            return;
        }
        String hash = encoder.encode(SENHA_PADRAO);

        usuarios.save(new Usuario("Administrador SaborJá", "admin@saborja.com", hash, "(47) 3000-0000", Perfil.ADMIN));
        Usuario cliente = new Usuario("Ana Souza", "cliente@saborja.com", hash, "(47) 99999-0001", Perfil.CLIENTE);
        Endereco casa = new Endereco("Rua Reinoldo Rau", "350", "Ap 204", "Centro", "Jaraguá do Sul", "SC", "89251-600");
        casa.setPrincipal(true);
        cliente.adicionarEndereco(casa);
        cliente.adicionarEndereco(new Endereco("Rua dos Imigrantes", "500", null, "Rau", "Jaraguá do Sul", "SC", "89254-430"));
        usuarios.save(cliente);

        Usuario carlos = usuarios.save(new Usuario("Carlos Lima", "restaurante@saborja.com", hash, "(47) 3371-1000", Perfil.RESTAURANTE));
        Usuario marina = usuarios.save(new Usuario("Marina Costa", "restaurante2@saborja.com", hash, "(47) 3371-2000", Perfil.RESTAURANTE));

        Usuario joao = usuarios.save(new Usuario("João Reis", "entregador@saborja.com", hash, "(47) 98888-0001", Perfil.ENTREGADOR));
        Entregador moto = new Entregador("123.456.789-00", TipoVeiculo.MOTO, "ABC1D23", joao);
        moto.alterarDisponibilidade(true);
        entregadores.save(moto);

        Map<String, Categoria> cat = Stream.of(
                        new Categoria("Pizza", "Pizzarias e massas"),
                        new Categoria("Japonesa", "Sushi, temaki e pratos quentes"),
                        new Categoria("Lanches", "Hambúrgueres e sanduíches"),
                        new Categoria("Italiana", "Culinária italiana"),
                        new Categoria("Brasileira", "Pratos feitos e comida caseira"),
                        new Categoria("Doces", "Sobremesas, bolos e açaí"))
                .map(categorias::save)
                .collect(Collectors.toMap(Categoria::getNome, Function.identity()));

        Restaurante pizzaria = restaurante("Pizzaria Bella Napoli", "12.345.678/0001-90", "(47) 3371-1000", "7.00", 40, carlos,
                new Endereco("Av. Marechal Deodoro da Fonseca", "1200", null, "Centro", "Jaraguá do Sul", "SC", "89251-700"),
                true, cat.get("Pizza"), cat.get("Italiana"));
        Produto margherita = produto(pizzaria, "Pizza Margherita", "Molho de tomate, mussarela e manjericão fresco", "49.90", true);
        Produto calabresa = produto(pizzaria, "Pizza Calabresa", "Calabresa fatiada, cebola e azeitonas", "52.90", true);
        produto(pizzaria, "Pizza Quatro Queijos", "Mussarela, provolone, parmesão e gorgonzola", "58.90", true);
        produto(pizzaria, "Lasanha à Bolonhesa", "Porção individual", "39.90", false);
        Produto refri = produto(pizzaria, "Refrigerante 2L", "Coca-Cola ou Guaraná", "14.00", true);
        restaurantes.save(pizzaria);

        Restaurante sushi = restaurante("Sushi Jaraguá", "23.456.789/0001-01", "(47) 3371-1500", "9.50", 50, carlos,
                new Endereco("Rua Barão do Rio Branco", "455", "Sala 2", "Centro", "Jaraguá do Sul", "SC", "89251-400"),
                true, cat.get("Japonesa"));
        produto(sushi, "Combinado 20 peças", "Sashimi, niguiri, uramaki e hossomaki", "79.90", true);
        produto(sushi, "Temaki Salmão", "Salmão, cream cheese e cebolinha", "32.90", true);
        produto(sushi, "Yakisoba Tradicional", "Macarrão, legumes e carne", "42.00", true);
        restaurantes.save(sushi);

        Restaurante burger = restaurante("Burger da Praça", "34.567.890/0001-12", "(47) 3371-2000", "5.00", 30, marina,
                new Endereco("Rua Walter Marquardt", "800", null, "Barra do Rio Molha", "Jaraguá do Sul", "SC", "89259-565"),
                true, cat.get("Lanches"));
        produto(burger, "X-Burger Clássico", "Pão brioche, blend 150 g, queijo e salada", "29.90", true);
        produto(burger, "X-Bacon Duplo", "Dois blends, bacon crocante e cheddar", "39.90", true);
        produto(burger, "Batata Frita Grande", "Porção de 400 g", "19.90", true);
        produto(burger, "Milkshake de Chocolate", "500 ml", "18.00", true);
        restaurantes.save(burger);

        Restaurante caseira = restaurante("Cozinha da Vó Ilse", "45.678.901/0001-23", "(47) 3371-2500", "4.00", 25, marina,
                new Endereco("Rua Expedicionário Gumercindo da Silva", "150", null, "Vila Nova", "Jaraguá do Sul", "SC", "89259-300"),
                false, cat.get("Brasileira"), cat.get("Doces"));
        produto(caseira, "Prato Feito do Dia", "Arroz, feijão, carne, salada e farofa", "24.90", true);
        produto(caseira, "Pudim de Leite", "Fatia", "9.90", true);
        restaurantes.save(caseira);

        // Um pedido já entregue e avaliado, para alimentar histórico, nota média e relatório
        Pedido entregue = new Pedido(cliente, pizzaria, casa, "Sem cebola, por favor");
        entregue.adicionarItem(margherita, 1, null);
        entregue.adicionarItem(calabresa, 1, "Bem assada");
        entregue.adicionarItem(refri, 1, null);
        Pagamento pix = new Pagamento(FormaPagamento.PIX, entregue.getValorTotal());
        entregue.definirPagamento(pix);
        pix.aprovar("PIX-DEMO-0001");
        entregue.atualizarStatus(StatusPedido.CONFIRMADO);
        entregue.atualizarStatus(StatusPedido.EM_PREPARO);
        entregue.atribuirEntregador(moto);
        entregue.atualizarStatus(StatusPedido.SAIU_PARA_ENTREGA);
        entregue.atualizarStatus(StatusPedido.ENTREGUE);
        pedidos.save(entregue);
        avaliacoes.save(new Avaliacao(entregue, 5, "Pizza chegou quentinha, recomendo!"));

        log.info("Dados de demonstração carregados. Contas (senha '{}'): admin@saborja.com, cliente@saborja.com, "
                + "restaurante@saborja.com, restaurante2@saborja.com, entregador@saborja.com", SENHA_PADRAO);
    }

    private static Restaurante restaurante(String nome, String cnpj, String telefone, String taxa, int tempo,
                                           Usuario responsavel, Endereco endereco, boolean aberto,
                                           Categoria... cats) {
        Restaurante r = new Restaurante(nome, cnpj, telefone, new BigDecimal(taxa), tempo, responsavel, endereco);
        for (Categoria c : cats) {
            r.adicionarCategoria(c);
        }
        if (aberto) {
            r.abrir();
        }
        return r;
    }

    private static Produto produto(Restaurante r, String nome, String descricao, String preco, boolean disponivel) {
        Produto p = new Produto(nome, descricao, new BigDecimal(preco));
        p.alterarDisponibilidade(disponivel);
        r.adicionarProduto(p);
        return p;
    }
}
