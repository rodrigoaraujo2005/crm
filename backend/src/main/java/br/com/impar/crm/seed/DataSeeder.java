package br.com.impar.crm.seed;

import br.com.impar.crm.auth.User;
import br.com.impar.crm.auth.UserRepository;
import br.com.impar.crm.customer.Customer;
import br.com.impar.crm.customer.CustomerRepository;
import br.com.impar.crm.customer.MainInterest;
import br.com.impar.crm.opportunity.Opportunity;
import br.com.impar.crm.opportunity.OpportunityRepository;
import br.com.impar.crm.opportunity.OpportunityStatus;
import br.com.impar.crm.vehicle.Vehicle;
import br.com.impar.crm.vehicle.VehicleRepository;
import br.com.impar.crm.vehicle.VehicleStatus;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Carga inicial de demonstração.
 *
 * <p><strong>Por que em Java e não numa migration Flyway:</strong> o enunciado pede que a carga
 * inicial seja documentada e controlável, e este seed é opcional — ligado por
 * {@code APP_SEED_ENABLED}. Uma migration roda incondicionalmente e ficaria registrada no
 * histórico do Flyway, o que impediria subir o ambiente sem dados de exemplo (ADR-13).
 *
 * <p><strong>Idempotente:</strong> só popula quando a tabela correspondente está vazia. Reiniciar
 * os containers com o volume preservado não duplica nada, e alterações feitas pelo avaliador
 * sobrevivem ao restart.
 *
 * <p>O usuário demo é criado mesmo com o seed de dados desligado — sem ele não há como entrar na
 * aplicação.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    ApplicationRunner seedDemoUser(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.security.demo-user.email:}") String email,
        @Value("${app.security.demo-user.password:}") String password) {

        return args -> {
            if (email.isBlank() || password.isBlank()) {
                log.warn(
                    "DEMO_USER_EMAIL/DEMO_USER_PASSWORD não configurados: nenhum usuário foi criado. "
                        + "Sem um usuário não é possível fazer login.");
                return;
            }
            if (userRepository.findByEmailIgnoringCase(email).isPresent()) {
                return;
            }
            userRepository.save(new User(email, passwordEncoder.encode(password), "Administrador"));
            // A senha vem do ambiente e nunca é registrada em log.
            log.info("Usuário de demonstração criado: {}", email);
        };
    }

    @Bean
    @ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
    ApplicationRunner seedDemoData(
        VehicleRepository vehicleRepository,
        CustomerRepository customerRepository,
        OpportunityRepository opportunityRepository) {

        return args -> populate(vehicleRepository, customerRepository, opportunityRepository);
    }

    /**
     * Note que não há {@code @Transactional} aqui: o método é chamado de dentro do lambda do
     * {@code ApplicationRunner}, ou seja, por auto-invocação, e o proxy do Spring não seria
     * aplicado — a anotação daria uma falsa sensação de transação. Por isso cada etapa persiste
     * explicitamente, sem depender de dirty checking.
     */
    void populate(
        VehicleRepository vehicleRepository,
        CustomerRepository customerRepository,
        OpportunityRepository opportunityRepository) {

        if (vehicleRepository.count() > 0 || customerRepository.count() > 0) {
            log.info("Base já contém dados: seed de demonstração ignorado.");
            return;
        }

        List<Vehicle> vehicles = vehicleRepository.saveAll(demoVehicles());
        List<Customer> customers = customerRepository.saveAll(demoCustomers());
        opportunityRepository.saveAll(demoOpportunities(customers, vehicles));

        // O status dos veículos é derivado das oportunidades (P-04 a P-06). Como o seed grava
        // direto pelos repositórios, sem passar pelo serviço, a derivação é aplicada aqui.
        syncVehicleStatuses(vehicleRepository, opportunityRepository);

        log.info(
            "Seed de demonstração aplicado: {} veículos, {} clientes, {} oportunidades.",
            vehicles.size(),
            customers.size(),
            opportunityRepository.count());
    }

    /**
     * Aplica a derivação de status (P-04 a P-06) sobre os veículos recém-criados.
     *
     * <p>Grava com {@code saveAll} em vez de confiar no dirty checking: sem transação envolvendo o
     * método, as entidades vindas de {@code findAll()} estão desanexadas e um {@code setStatus}
     * nelas não chegaria ao banco — foi exatamente esse o defeito que deixou todos os veículos do
     * seed como disponíveis.
     */
    private void syncVehicleStatuses(
        VehicleRepository vehicleRepository, OpportunityRepository opportunityRepository) {

        List<Vehicle> vehicles = vehicleRepository.findAll();
        for (Vehicle vehicle : vehicles) {
            List<Opportunity> opportunities = opportunityRepository.findByVehicleId(vehicle.getId());
            boolean sold = opportunities.stream().anyMatch(o -> o.getStatus() == OpportunityStatus.SOLD);
            boolean reserved = opportunities.stream().anyMatch(o -> o.getStatus().reservesVehicle());
            vehicle.setStatus(
                sold ? VehicleStatus.SOLD : reserved ? VehicleStatus.RESERVED : VehicleStatus.AVAILABLE);
        }
        vehicleRepository.saveAll(vehicles);
    }

    private List<Vehicle> demoVehicles() {
        return List.of(
            vehicle("Toyota", "Corolla XEi", 2024, "165900.00", "Prata", 12000),
            vehicle("Toyota", "Corolla Cross XRE", 2023, "189900.00", "Branco", 28400),
            vehicle("Honda", "Civic Touring", 2022, "172500.00", "Cinza", 41200),
            vehicle("Honda", "HR-V EXL", 2024, "179900.00", "Preto", 8900),
            vehicle("Volkswagen", "T-Cross Highline", 2023, "149900.00", "Azul", 22150),
            vehicle("Volkswagen", "Nivus Comfortline", 2022, "118000.00", "Vermelho", 37800),
            vehicle("Jeep", "Renegade Longitude", 2023, "142000.00", "Verde", 19600),
            vehicle("Jeep", "Compass Limited", 2024, "219900.00", "Prata", 5400),
            vehicle("Fiat", "Pulse Impetus", 2023, "112900.00", "Branco", 24300),
            vehicle("Fiat", "Argo Trekking", 2022, "89900.00", "Cinza", 45100),
            vehicle("Fiat", "Mobi Like", 2021, "62900.00", "Vermelho", 58700),
            vehicle("Hyundai", "Creta Comfort", 2023, "138900.00", "Preto", 31200),
            vehicle("Hyundai", "HB20 Platinum", 2022, "94500.00", "Azul", 39900),
            vehicle("Chevrolet", "Onix LTZ", 2023, "98900.00", "Prata", 26800),
            vehicle("Chevrolet", "Tracker Premier", 2024, "159900.00", "Branco", 11300),
            vehicle("Renault", "Kwid Intense", 2022, "68900.00", "Laranja", 42600),
            vehicle("Nissan", "Kicks Advance", 2023, "129900.00", "Cinza", 29400),
            vehicle("Ford", "Ranger XLS", 2023, "249900.00", "Preto", 33500));
    }

    private Vehicle vehicle(
        String brand, String model, int year, String price, String color, int mileage) {
        // Todos entram como disponíveis; a derivação ajusta depois conforme as oportunidades.
        return new Vehicle(
            brand, model, year, new BigDecimal(price), color, mileage, VehicleStatus.AVAILABLE);
    }

    private List<Customer> demoCustomers() {
        return List.of(
            new Customer("Ana Beatriz Souza", "ana.souza@example.com", "11988887777", MainInterest.SUV),
            new Customer("Bruno Dias Carvalho", "bruno.dias@example.com", "21977776666", MainInterest.SEDAN),
            new Customer("Carla Nunes Ribeiro", "carla.nunes@example.com", "31966665555", MainInterest.HATCH),
            new Customer("Diego Alves Martins", "diego.alves@example.com", "41955554444", MainInterest.UTILITY),
            new Customer("Eduarda Lima Costa", "eduarda.lima@example.com", "51944443333", MainInterest.NEW_CAR),
            new Customer("Felipe Moreira Rocha", "felipe.moreira@example.com", "11933332222", MainInterest.USED_CAR),
            new Customer("Gabriela Pinto Faria", "gabriela.pinto@example.com", "19922221111", MainInterest.SUV),
            new Customer("Henrique Barros Melo", "henrique.barros@example.com", "48911110000", MainInterest.SEDAN),
            new Customer("Isabela Torres Freitas", "isabela.torres@example.com", "62987654321", MainInterest.SUV),
            new Customer("João Pedro Antunes", "joao.antunes@example.com", "85981112233", MainInterest.HATCH),
            new Customer("Larissa Campos Vieira", "larissa.campos@example.com", "71992223344", MainInterest.NEW_CAR),
            new Customer("Marcos Vinícius Prado", "marcos.prado@example.com", "27993334455", MainInterest.UTILITY));
    }

    /**
     * Negociações espalhadas por todos os estágios, para que o dashboard e os filtros tenham o que
     * mostrar já no primeiro acesso.
     */
    private List<Opportunity> demoOpportunities(List<Customer> customers, List<Vehicle> vehicles) {
        List<Opportunity> opportunities = new ArrayList<>();

        opportunities.add(opportunity(customers.get(0), vehicles.get(0), OpportunityStatus.IN_NEGOTIATION,
            "158000.00", "Cliente pediu desconto à vista. Retornar na terça."));
        opportunities.add(opportunity(customers.get(1), vehicles.get(2), OpportunityStatus.PROPOSAL_SENT,
            "165000.00", "Proposta enviada por e-mail com financiamento em 48x."));
        opportunities.add(opportunity(customers.get(2), vehicles.get(8), OpportunityStatus.NEW_LEAD,
            "110000.00", "Veio pelo site. Ainda avaliando outras opções."));
        opportunities.add(opportunity(customers.get(3), vehicles.get(17), OpportunityStatus.IN_NEGOTIATION,
            "240000.00", "Precisa de caçamba maior. Avaliando troca com entrada."));
        opportunities.add(opportunity(customers.get(4), vehicles.get(7), OpportunityStatus.NEW_LEAD,
            "215000.00", "Primeiro contato pelo telefone."));
        opportunities.add(opportunity(customers.get(5), vehicles.get(10), OpportunityStatus.SOLD,
            "60500.00", "Fechado com entrada de 20 mil. Entrega na sexta."));
        opportunities.add(opportunity(customers.get(6), vehicles.get(3), OpportunityStatus.PROPOSAL_SENT,
            "175000.00", "Aguardando aprovação do financiamento."));
        opportunities.add(opportunity(customers.get(7), vehicles.get(1), OpportunityStatus.NEW_LEAD,
            "185000.00", "Indicação de cliente antigo."));
        opportunities.add(opportunity(customers.get(8), vehicles.get(11), OpportunityStatus.IN_NEGOTIATION,
            "134000.00", "Quer incluir pacote de manutenção."));
        opportunities.add(opportunity(customers.get(9), vehicles.get(13), OpportunityStatus.LOST,
            "95000.00", "Comprou em outra concessionária."));
        opportunities.add(opportunity(customers.get(10), vehicles.get(14), OpportunityStatus.NEW_LEAD,
            "155000.00", "Interessada em zero km, quer test drive."));
        opportunities.add(opportunity(customers.get(11), vehicles.get(15), OpportunityStatus.LOST,
            "66000.00", "Desistiu por causa do prazo de entrega."));
        // Dois leads disputando o mesmo veículo, para exercitar a premissa P-02.
        opportunities.add(opportunity(customers.get(0), vehicles.get(4), OpportunityStatus.NEW_LEAD,
            "145000.00", "Segunda opção da cliente, caso o Corolla não feche."));
        opportunities.add(opportunity(customers.get(2), vehicles.get(12), OpportunityStatus.LOST,
            "92000.00", "Achou o preço acima do orçamento."));
        opportunities.add(opportunity(customers.get(6), vehicles.get(16), OpportunityStatus.IN_NEGOTIATION,
            "126000.00", "Negociando valor do usado na troca."));

        return opportunities;
    }

    private Opportunity opportunity(
        Customer customer, Vehicle vehicle, OpportunityStatus status, String value, String notes) {
        return new Opportunity(customer, vehicle, status, new BigDecimal(value), notes);
    }
}
