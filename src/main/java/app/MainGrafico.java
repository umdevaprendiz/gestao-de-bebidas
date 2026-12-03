package app;

import java.awt.Dimension;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import excecoes.DadosInvalidosException;
import excecoes.EstoqueInsuficienteException;
import excecoes.GestaoBebidasException;
import modelo.Bebida;
import modelo.Cerveja;
import modelo.Refrigerante;
import modelo.Suco;
import modelo.Venda;
import modelo.Vinho;
import persistencia.ArquivoRepositorio;
import servico.DadosExemplo;
import servico.GerenciadorBebidas;
import servico.OperacoesBebidas;

public class MainGrafico {

    private static final String TITULO = "Gerenciamento de Bebidas";
    private static final int LIMITE_ESTOQUE_BAIXO = 10;

    private static final String[] OPERACOES = {
            "Cadastrar bebida",
            "Listar bebidas",
            "Buscar bebida por nome",
            "Reabastecer estoque",
            "Registrar venda",
            "Remover bebida",
            "Relatório do estoque",
            "Histórico de vendas",
            "Salvar dados",
            "Salvar e sair"
    };

    private static OperacoesBebidas gerenciador;

    public static void main(String[] args) {
        ArquivoRepositorio repositorio = new ArquivoRepositorio(Paths.get("dados"));
        gerenciador = new GerenciadorBebidas(repositorio);

        carregarDados(repositorio);
        executarMenu();
    }

    private static void carregarDados(ArquivoRepositorio repositorio) {
        try {
            if (repositorio.existemDados()) {
                gerenciador.carregar();
            } else {
                DadosExemplo.popular(gerenciador);
                gerenciador.salvar();
                mensagem("Primeira execução: carreguei " + gerenciador.contarBebidas()
                        + " bebidas de exemplo.");
            }
        } catch (IOException e) {
            erro("Não foi possível ler/gravar os arquivos de dados:\n" + e.getMessage());
        } catch (GestaoBebidasException e) {
            erro("Erro ao preparar os dados:\n" + e.getMessage());
        }
    }

    private static boolean salvarDados() {
        try {
            gerenciador.salvar();
            return true;
        } catch (IOException e) {
            erro("Não foi possível salvar os dados:\n" + e.getMessage());
            return false;
        }
    }

    private static void executarMenu() {
        boolean sair = false;
        while (!sair) {
            Object escolha = JOptionPane.showInputDialog(null, "Escolha uma operação:", TITULO,
                    JOptionPane.QUESTION_MESSAGE, null, OPERACOES, OPERACOES[0]);

            if (escolha == null) {
                sair = true;
            } else {
                int opcao = Arrays.asList(OPERACOES).indexOf(escolha);
                try {
                    sair = executarOperacao(opcao);
                } catch (EstoqueInsuficienteException e) {
                    erro("Venda não realizada!\n" + e.getMessage());
                } catch (GestaoBebidasException e) {
                    erro(e.getMessage());
                }
            }
        }

        if (salvarDados()) {
            mensagem("Dados salvos na pasta 'dados'. Até logo!");
        }
    }

    private static boolean executarOperacao(int opcao) throws GestaoBebidasException {
        switch (opcao) {
            case 0:
                cadastrarBebida();
                break;
            case 1:
                listarBebidas();
                break;
            case 2:
                buscarBebidas();
                break;
            case 3:
                reabastecerEstoque();
                break;
            case 4:
                registrarVenda();
                break;
            case 5:
                removerBebida();
                break;
            case 6:
                exibirRelatorio();
                break;
            case 7:
                exibirHistoricoVendas();
                break;
            case 8:
                if (salvarDados()) {
                    mensagem("Dados salvos na pasta 'dados'.");
                }
                break;
            case 9:
                return true;
            default:
                break;
        }
        return false;
    }

    private static void cadastrarBebida() throws GestaoBebidasException {
        String[] tipos = {"Cerveja", "Vinho", "Refrigerante", "Suco"};
        Object escolhido = JOptionPane.showInputDialog(null, "Tipo de bebida:", TITULO,
                JOptionPane.QUESTION_MESSAGE, null, tipos, tipos[0]);
        if (escolhido == null) {
            return;
        }
        String tipo = (String) escolhido;

        JTextField campoNome = new JTextField();
        JTextField campoPreco = new JTextField();
        JTextField campoQuantidade = new JTextField();
        JTextField campoVolume = new JTextField();
        JTextField campoA = new JTextField();
        JTextField campoB = new JTextField();
        JCheckBox caixa = new JCheckBox();

        ArrayList<Object> formulario = new ArrayList<>();
        formulario.add("Nome:");
        formulario.add(campoNome);
        formulario.add("Preço sem imposto (R$):");
        formulario.add(campoPreco);
        formulario.add("Quantidade em estoque:");
        formulario.add(campoQuantidade);
        formulario.add("Volume (ml):");
        formulario.add(campoVolume);

        switch (tipo) {
            case "Cerveja":
                formulario.add("Teor alcoólico (%):");
                formulario.add(campoA);
                formulario.add("Estilo (ex.: Pilsen, IPA):");
                formulario.add(campoB);
                break;
            case "Vinho":
                formulario.add("Teor alcoólico (%):");
                formulario.add(campoA);
                formulario.add("Tipo (Tinto, Branco, Rosé):");
                formulario.add(campoB);
                break;
            case "Refrigerante":
                formulario.add("Sabor:");
                formulario.add(campoA);
                caixa.setText("É diet/zero");
                formulario.add(caixa);
                break;
            default:
                formulario.add("Fruta:");
                formulario.add(campoA);
                caixa.setText("É 100% natural");
                formulario.add(caixa);
                break;
        }

        int resposta = JOptionPane.showConfirmDialog(null, formulario.toArray(), "Cadastrar " + tipo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resposta != JOptionPane.OK_OPTION) {
            return;
        }

        int id = gerenciador.gerarProximoId();
        String nome = campoNome.getText();
        double preco = converterDouble(campoPreco.getText(), "preço");
        int quantidade = converterInt(campoQuantidade.getText(), "quantidade");
        int volumeMl = converterInt(campoVolume.getText(), "volume");

        Bebida nova;
        switch (tipo) {
            case "Cerveja":
                nova = new Cerveja(id, nome, preco, quantidade, volumeMl,
                        converterDouble(campoA.getText(), "teor alcoólico"), campoB.getText());
                break;
            case "Vinho":
                nova = new Vinho(id, nome, preco, quantidade, volumeMl,
                        converterDouble(campoA.getText(), "teor alcoólico"), campoB.getText());
                break;
            case "Refrigerante":
                nova = new Refrigerante(id, nome, preco, quantidade, volumeMl,
                        campoA.getText(), caixa.isSelected());
                break;
            default:
                nova = new Suco(id, nome, preco, quantidade, volumeMl,
                        campoA.getText(), caixa.isSelected());
                break;
        }

        gerenciador.cadastrar(nova);
        salvarDados();
        mensagem("Bebida cadastrada com sucesso! (ID " + id + ")");
    }

    private static void listarBebidas() {
        List<Bebida> lista = gerenciador.listarOrdenadas();
        if (lista.isEmpty()) {
            mensagem("Nenhuma bebida cadastrada.");
            return;
        }
        mostrarTexto("Bebidas cadastradas", montarTexto(lista));
    }

    private static void buscarBebidas() {
        String trecho = perguntar("Digite parte do nome:");
        if (trecho == null) {
            return;
        }
        List<Bebida> encontradas = gerenciador.buscarPorNome(trecho.trim());
        if (encontradas.isEmpty()) {
            mensagem("Nenhuma bebida encontrada para '" + trecho.trim() + "'.");
            return;
        }
        mostrarTexto("Resultado da busca", montarTexto(encontradas));
    }

    private static void reabastecerEstoque() throws GestaoBebidasException {
        Bebida bebida = escolherBebida("Qual bebida deseja reabastecer?");
        if (bebida == null) {
            return;
        }
        String texto = perguntar("Unidades a adicionar:");
        if (texto == null) {
            return;
        }

        gerenciador.reabastecer(bebida.getId(), converterInt(texto, "unidades"));
        salvarDados();
        mensagem("Estoque atualizado: " + bebida.getNome() + " agora tem "
                + bebida.getQuantidade() + " unidade(s).");
    }

    private static void registrarVenda() throws GestaoBebidasException {
        Bebida bebida = escolherBebida("Qual bebida foi vendida?");
        if (bebida == null) {
            return;
        }

        if (bebida.isAlcoolica() && JOptionPane.showConfirmDialog(null,
                "Bebida alcoólica. O cliente tem 18 anos ou mais?", TITULO,
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            mensagem("Venda cancelada: proibida para menores de 18 anos.");
            return;
        }

        String texto = perguntar("Quantidade:");
        if (texto == null) {
            return;
        }

        Venda venda = gerenciador.vender(bebida.getId(), converterInt(texto, "quantidade"));
        salvarDados();

        String aviso = "";
        if (bebida.isEstoqueBaixo(LIMITE_ESTOQUE_BAIXO)) {
            aviso = "\n\nAtenção: estoque baixo de '" + bebida.getNome() + "' ("
                    + bebida.getQuantidade() + " un.).";
        }
        mensagem("Venda registrada!\n" + venda + aviso);
    }

    private static void removerBebida() throws GestaoBebidasException {
        Bebida bebida = escolherBebida("Qual bebida deseja remover?");
        if (bebida == null) {
            return;
        }

        int resposta = JOptionPane.showConfirmDialog(null,
                "Remover '" + bebida.getNome() + "' do sistema?", TITULO, JOptionPane.YES_NO_OPTION);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }

        gerenciador.remover(bebida.getId());
        salvarDados();
        mensagem("Bebida removida.");
    }

    private static void exibirRelatorio() {
        StringBuilder texto = new StringBuilder();
        texto.append("Tipos de bebida cadastrados: ").append(gerenciador.contarBebidas()).append("\n");
        texto.append("Unidades em estoque: ").append(gerenciador.contarUnidadesEmEstoque()).append("\n");
        texto.append(String.format("Valor do estoque (c/ imposto): R$ %.2f\n",
                gerenciador.calcularValorTotalEstoque()));
        texto.append(String.format("Imposto embutido no estoque: R$ %.2f\n",
                gerenciador.calcularImpostoTotalEstoque()));
        texto.append(String.format("Total já vendido: R$ %.2f\n", gerenciador.calcularTotalVendido()));

        texto.append("\nBebidas com estoque baixo (menos de ").append(LIMITE_ESTOQUE_BAIXO)
                .append(" unidades):\n");
        List<Bebida> baixas = gerenciador.listarEstoqueBaixo(LIMITE_ESTOQUE_BAIXO);
        if (baixas.isEmpty()) {
            texto.append("  Nenhuma. Tudo certo!");
        }
        for (Bebida bebida : baixas) {
            texto.append("  - ").append(bebida.getNome()).append(" (")
                    .append(bebida.getQuantidade()).append(" un.)\n");
        }
        mensagem(texto.toString());
    }

    private static void exibirHistoricoVendas() {
        if (gerenciador.getVendas().isEmpty()) {
            mensagem("Nenhuma venda registrada ainda.");
            return;
        }
        StringBuilder texto = new StringBuilder();
        for (Venda venda : gerenciador.getVendas()) {
            texto.append(venda).append("\n");
        }
        texto.append("\n").append(String.format("Total vendido: R$ %.2f", gerenciador.calcularTotalVendido()));
        mostrarTexto("Histórico de vendas", texto.toString());
    }

    private static Bebida escolherBebida(String pergunta) {
        List<Bebida> lista = gerenciador.listarOrdenadas();
        if (lista.isEmpty()) {
            mensagem("Nenhuma bebida cadastrada.");
            return null;
        }

        String[] opcoes = new String[lista.size()];
        for (int i = 0; i < lista.size(); i++) {
            Bebida bebida = lista.get(i);
            opcoes[i] = bebida.getNome() + " - " + bebida.getVolumeMl() + " ml (ID " + bebida.getId()
                    + ", estoque " + bebida.getQuantidade() + ")";
        }

        Object escolha = JOptionPane.showInputDialog(null, pergunta, TITULO,
                JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[0]);
        if (escolha == null) {
            return null;
        }
        return lista.get(Arrays.asList(opcoes).indexOf(escolha));
    }

    private static String montarTexto(List<Bebida> bebidas) {
        StringBuilder texto = new StringBuilder();
        for (Bebida bebida : bebidas) {
            texto.append(bebida).append("\n");
        }
        return texto.toString();
    }

    private static String perguntar(String pergunta) {
        return JOptionPane.showInputDialog(null, pergunta, TITULO, JOptionPane.QUESTION_MESSAGE);
    }

    private static void mensagem(String texto) {
        JOptionPane.showMessageDialog(null, texto, TITULO, JOptionPane.INFORMATION_MESSAGE);
    }

    private static void erro(String texto) {
        JOptionPane.showMessageDialog(null, texto, TITULO, JOptionPane.ERROR_MESSAGE);
    }

    private static void mostrarTexto(String titulo, String texto) {
        JTextArea area = new JTextArea(texto);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane painel = new JScrollPane(area);
        painel.setPreferredSize(new Dimension(900, 300));
        JOptionPane.showMessageDialog(null, painel, titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    private static int converterInt(String texto, String campo) throws DadosInvalidosException {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("O campo '" + campo + "' deve ser um número inteiro.");
        }
    }

    private static double converterDouble(String texto, String campo) throws DadosInvalidosException {
        try {
            return Double.parseDouble(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("O campo '" + campo + "' deve ser um número (ex.: 4,50).");
        }
    }
}
