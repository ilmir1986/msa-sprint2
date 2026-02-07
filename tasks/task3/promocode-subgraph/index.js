import { ApolloServer } from '@apollo/server';
import { startStandaloneServer } from '@apollo/server/standalone';
import { buildSubgraphSchema } from '@apollo/subgraph';
import gql from 'graphql-tag';
import fetch from 'node-fetch';

const MONOLITH_URL = 'http://hotelio-monolith:8080';


const typeDefs = gql`
  extend schema
    @link(url: "https://specs.apollo.dev/federation/v2.0", import: ["@key", "@external", "@override", "@requires"])

  extend type Booking @key(fields: "id") {
    id: ID! @external
    promoCode: String @external
    discountPercent: Float! @override(from: "booking")
    discountInfo: DiscountInfo @requires(fields: "promoCode")
  }

  type DiscountInfo {
    isValid: Boolean!
    originalDiscount: Float!
    finalDiscount: Float!
    description: String
    expiresAt: String
    applicableHotels: [ID!]!
  }
`;

const resolvers = {
  Booking: {
    // Переопределяем discountPercent — теперь он приходит отсюда
    discountPercent: async (parent) => {
      const { promoCode } = parent;
      if (!promoCode) return 0.0;

      try {
        // Вызываем монолит для валидации промокода
        // ⚠️ В реальности нужно знать userId и hotelId, но в parent их нет
        // Для MVP используем заглушку или предположим, что discount уже известен
        // Альтернатива: хранить finalDiscount в booking-service и передавать его сюда
        // Пока вернём значение из parent как есть (но тип Float!)
        return parseFloat(parent.discountPercent) || 0.0;
      } catch (error) {
        console.error('Error resolving discountPercent:', error);
        return 0.0;
      }
    },

    // Дополнительная информация о промокоде
    discountInfo: async (parent) => {
      const { promoCode } = parent;
      if (!promoCode) {
        return {
          isValid: false,
          originalDiscount: 0.0,
          finalDiscount: 0.0,
          description: null,
          expiresAt: null,
          applicableHotels: []
        };
      }

      try {
        // Заглушка: в реальности нужно вызывать монолит
        // Например: POST /api/promos/validate?code=...&userId=...&hotelId=...
        // Но у нас нет userId/hotelId в этом контексте
        // Поэтому возвращаем демо-данные
        return {
          isValid: true,
          originalDiscount: parseFloat(parent.discountPercent) || 10.0,
          finalDiscount: (parseFloat(parent.discountPercent) || 10.0) + 5.0, // пример логики
          description: "Сезонная акция",
          expiresAt: "2026-12-31",
          applicableHotels: ["hotel1", "hotel2"]
        };
      } catch (error) {
        console.error('Error resolving discountInfo:', error);
        return {
          isValid: false,
          originalDiscount: 0.0,
          finalDiscount: 0.0,
          description: "Ошибка проверки",
          expiresAt: null,
          applicableHotels: []
        };
      }
    }
  }
};

const server = new ApolloServer({
  schema: buildSubgraphSchema([{ typeDefs, resolvers }]),
});

startStandaloneServer(server, {
  listen: { port: 4003 },
}).then(() => {
  console.log('✅ Promocode subgraph ready at http://localhost:4003/');
});