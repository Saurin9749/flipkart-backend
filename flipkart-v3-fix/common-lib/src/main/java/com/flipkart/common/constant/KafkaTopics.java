package com.flipkart.common.constant;

public final class KafkaTopics {

    private KafkaTopics() {}


    public static final String ORDER_CREATED        = "flipkart.order.created";
    public static final String ORDER_CONFIRMED      = "flipkart.order.confirmed";
    public static final String ORDER_CANCELLED      = "flipkart.order.cancelled";
    public static final String ORDER_SHIPPED        = "flipkart.order.shipped";
    public static final String ORDER_DELIVERED      = "flipkart.order.delivered";


    public static final String PAYMENT_INITIATED    = "flipkart.payment.initiated";
    public static final String PAYMENT_PROCESSED    = "flipkart.payment.processed";
    public static final String PAYMENT_FAILED       = "flipkart.payment.failed";
    public static final String PAYMENT_REFUNDED     = "flipkart.payment.refunded";


    public static final String INVENTORY_RESERVE    = "flipkart.inventory.reserve";
    public static final String INVENTORY_RESERVED   = "flipkart.inventory.reserved";
    public static final String INVENTORY_RELEASE    = "flipkart.inventory.release";


    public static final String NOTIFICATION_EMAIL   = "flipkart.notification.email";
    public static final String NOTIFICATION_SMS     = "flipkart.notification.sms";
    public static final String NOTIFICATION_PUSH    = "flipkart.notification.push";


    public static final String USER_REGISTERED      = "flipkart.user.registered";
    public static final String USER_PASSWORD_RESET  = "flipkart.user.password.reset";


    public static final String REVIEW_CREATED       = "flipkart.review.created";
    public static final String REVIEW_APPROVED      = "flipkart.review.approved";
}
