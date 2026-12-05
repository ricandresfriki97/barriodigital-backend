package cl.duoc.barriodigital.requests.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static cl.duoc.barriodigital.requests.messaging.RabbitTopology.*;

/**
 * Topología: 3 exchanges, 3 colas (+3 DLQ) y sus bindings.
 * RabbitAdmin declara todo esto automáticamente al abrir la primera conexión.
 * Las colas son "quorum" (replicadas en los 2 nodos del clúster).
 */
@Configuration
public class RabbitConfig {

    // ---------- Exchanges ----------
    @Bean
    public DirectExchange cmdExchange() {
        return new DirectExchange(EX_CMD, true, false);
    }

    @Bean
    public TopicExchange evtExchange() {
        return new TopicExchange(EX_EVT, true, false);
    }

    @Bean
    public DirectExchange dlxExchange() {
        return new DirectExchange(EX_DLX, true, false);
    }

    // ---------- Colas principales: si un mensaje es rechazado sin reencolar, va al DLX -> DLQ ----------
    private Queue mainQueue(String name) {
        return QueueBuilder.durable(name).quorum()
                .deadLetterExchange(EX_DLX)
                .deadLetterRoutingKey(dlq(name))
                .build();
    }

    private Queue deadQueue(String name) {
        return QueueBuilder.durable(dlq(name)).quorum().build();
    }

    @Bean public Queue emailQueue() { return mainQueue(Q_EMAIL); }
    @Bean public Queue smsQueue() { return mainQueue(Q_SMS); }
    @Bean public Queue tramiteEvtQueue() { return mainQueue(Q_EVT_TRAMITE); }

    @Bean public Queue emailDlq() { return deadQueue(Q_EMAIL); }
    @Bean public Queue smsDlq() { return deadQueue(Q_SMS); }
    @Bean public Queue tramiteEvtDlq() { return deadQueue(Q_EVT_TRAMITE); }

    // ---------- Bindings ----------
    @Bean public Binding emailBinding() { return BindingBuilder.bind(emailQueue()).to(cmdExchange()).with(RK_EMAIL); }
    @Bean public Binding smsBinding() { return BindingBuilder.bind(smsQueue()).to(cmdExchange()).with(RK_SMS); }
    @Bean public Binding tramiteEvtBinding() { return BindingBuilder.bind(tramiteEvtQueue()).to(evtExchange()).with(RK_EVT_TRAMITE); }

    @Bean public Binding emailDlqBinding() { return BindingBuilder.bind(emailDlq()).to(dlxExchange()).with(dlq(Q_EMAIL)); }
    @Bean public Binding smsDlqBinding() { return BindingBuilder.bind(smsDlq()).to(dlxExchange()).with(dlq(Q_SMS)); }
    @Bean public Binding tramiteEvtDlqBinding() { return BindingBuilder.bind(tramiteEvtDlq()).to(dlxExchange()).with(dlq(Q_EVT_TRAMITE)); }

    // ---------- JSON ----------
    // INFERRED: el consumidor usa el tipo del parámetro del @RabbitListener, no el header __TypeId__
    // (así el productor y el consumidor pueden tener sus propias clases en paquetes distintos).
    @Bean
    public MessageConverter jacksonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        typeMapper.setTrustedPackages("*");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
