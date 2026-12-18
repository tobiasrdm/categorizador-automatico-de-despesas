package br.com.trm.categorizadorautomaticodedespesas;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class LeitorDeDespesasAPatirDeLinhas {
	
	public ReceitasEDespesas lerDespesas(String stringDespesas) {
		if (stringDespesas.indexOf("\t") == -1) {
			return lerDespesasFromFaturaPdfNuBank(stringDespesas);
		} else {
			return lerDespesasDoHtmlAcessoPeloSiteNuBank(stringDespesas);
		}
	}
	
	private ReceitasEDespesas lerDespesasDoHtmlAcessoPeloSiteNuBank(String stringDespesas) {
		// Substitui todos os Enters por Tab, colocando todos os registros em uma única linha
		stringDespesas = stringDespesas.replace("\n\n", "\t");
		List<String> campos = Arrays.asList(stringDespesas.split("\t"));
		List<String> valoresDosCampos = new ArrayList<>();
		List<List<String>> valoresDosRegistros = new ArrayList<>();
		for (int campo = 0; campo < campos.size(); campo++) {
			String valorDoCampoAtual = campos.get(campo); 
			valoresDosCampos.add(valorDoCampoAtual);
			// Verificando se é o último campo do registro
			if (valorDoCampoAtual != null && (valorDoCampoAtual.startsWith("R$") || valorDoCampoAtual.startsWith("-R$"))) {
				valoresDosRegistros.add(valoresDosCampos);
				// Inicia novo registro
				valoresDosCampos = new ArrayList<>();
			}
		}
		ReceitasEDespesas receitasEDespesas = new ReceitasEDespesas();
		for (List<String> valoresDasColunas : valoresDosRegistros) {
			int indexColunaValor = valoresDasColunas.size() -1;//Última coluna
			int indexColunaDescricao = indexColunaValor -1;//Penúltima coluna
			Despesa despesa = new Despesa();
			despesa.setDescricao(valoresDasColunas.get(indexColunaDescricao).trim());
			if (despesa.getDescricao().endsWith(" -")) {
				// Removendo o sufixo " -" da descrição
				despesa.setDescricao(despesa.getDescricao().substring(0, despesa.getDescricao().lastIndexOf(" -")));
			}
			// Remove os pontos agrupadores de milhar e depois substitui vírgula
			// decimal por ponto decimal
			BigDecimal valorPositivoOuNegativo = new BigDecimal(valoresDasColunas.get(indexColunaValor).replace("R$ ", "").replace(".", "").replace(",", "."));
			despesa.setValor(converteParaValorPositivo(valorPositivoOuNegativo));
			despesa.setTipoDeLancamento(identificaTipoDeLancamento(despesa.getDescricao(), valorPositivoOuNegativo));
			despesa.setRealizado("NÃO");
			if (despesa.getValor().compareTo(BigDecimal.ZERO) != 0) {
				if (TipoDeLancamento.DESPESA.equals(despesa.getTipoDeLancamento())) {
					receitasEDespesas.getDespesas().add(despesa);
				} else {
					receitasEDespesas.getReceitas().add(despesa);
				}
			}
		}
		return receitasEDespesas;
	}
	
	private ReceitasEDespesas lerDespesasFromFaturaPdfNuBank(String stringDespesas) {
		ReceitasEDespesas receitasEDespesas = new ReceitasEDespesas();
		List<String> registros = Arrays.asList(stringDespesas.split("\n"));
		for (String registro: registros) {
			Despesa despesa = new Despesa();
			registro = registro.replace("−R$", "-R$");//O primeiro não é um sinal de menos, é outro caractere que causa erro
			int inicioDoCampoValor = registro.lastIndexOf("-R$ ");
			if (inicioDoCampoValor == -1) {
				inicioDoCampoValor = registro.lastIndexOf("R$ ");
			}
			
			int inicioDoCampoDescricao = "01 AGO ".length();
			if (registro.indexOf("••••") >= 0) {
				inicioDoCampoDescricao = "01 AGO •••• 9999 ".length();
			}
			
			despesa.setDescricao(registro.substring(inicioDoCampoDescricao, inicioDoCampoValor -1).trim());
			// Remove os pontos agrupadores de milhar e depois substitui vírgula
			// decimal por ponto decimal
			BigDecimal valorPositivoOuNegativo = new BigDecimal(registro.substring(inicioDoCampoValor).replace("R$ ", "").replace(".", "").replace(",", "."));
			despesa.setValor(converteParaValorPositivo(valorPositivoOuNegativo));
			despesa.setTipoDeLancamento(identificaTipoDeLancamento(despesa.getDescricao(), valorPositivoOuNegativo));
			despesa.setRealizado("NÃO");
			if (despesa.getValor().compareTo(BigDecimal.ZERO) != 0) {
				if (TipoDeLancamento.DESPESA.equals(despesa.getTipoDeLancamento())) {
					receitasEDespesas.getDespesas().add(despesa);
				} else {
					receitasEDespesas.getReceitas().add(despesa);
				}
			}
		}
		return receitasEDespesas;
	}
	
	/**
	 * 
	 * @param despesa
	 * @return se é uma receita ou uma despesa.
	 */
	private TipoDeLancamento identificaTipoDeLancamento(String descricao, BigDecimal valorPositivoOuNegativo) {
		if ("Pagamento recebido".equals(descricao)) {
			// Se a descrição é "Pagamento recebido", então não é uma despesa, mas sim uma
			// receita/crédito.
			return TipoDeLancamento.RECEITA;
		}
		// Só coloca na lista se o valor da despesa for maior ou igual a zero.
		// Se for menor que zero então não é uma despesa, mas sim uma receita/crédito
		if (valorPositivoOuNegativo.compareTo(BigDecimal.ZERO) < 0) {
			return TipoDeLancamento.RECEITA;
		}
		return TipoDeLancamento.DESPESA;
	}
	
	/**
	 * Sempre retorna o valor positivo. Se o valor é negativo, multiplica por -1. 
	 * @param valorPositivoOuNegativo
	 * @return o valor positivo.
	 */
	private BigDecimal converteParaValorPositivo(BigDecimal valorPositivoOuNegativo) {
		if (valorPositivoOuNegativo.compareTo(BigDecimal.ZERO) < 0) {
			return valorPositivoOuNegativo.multiply(BigDecimal.valueOf(-1));
		}
		return valorPositivoOuNegativo;
	}
}
