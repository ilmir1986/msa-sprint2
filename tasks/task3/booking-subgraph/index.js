import { ApolloServer } from '@apollo/server';
import { startStandaloneServer } from '@apollo/server/standalone';
import { buildSubgraphSchema } from '@apollo/subgraph';
import gql from 'graphql-tag';
import fetch from 'node-fetch';

const MONOLITH_URL = 'http://hotelio-monolith:8080';

const typeDefs = gql`
  type Booking @key(fields: "id") {
    id: ID!
    userId: String!
    hotelId: String!
    promoCode: String
    discountPercent: Float!
    hotel: Hotel!
  }

  extend type Hotel @key(fields: "id") {
    id: ID! @external
  }

  type Query {
    bookingsByUser(userId: String!): [Booking]
  }
`;

const resolvers = {
  Booking: {
    hotel: ({ hotelId }) => ({ __typename: 'Hotel', id: hotelId }),
  },
  Query: {
        bookingsByUser: async (_, { userId }, { req }) => {
          console.log('🔍 bookingsByUser called with userId:', userId);
          console.log('🔐 Authorized userid header:', req.headers?.userid);

          const authorizedUserId = req.headers?.userid;
          if (authorizedUserId !== userId) {
            console.warn(`❌ ACL mismatch: expected ${authorizedUserId}, got ${userId}`);
            return [];
          }

          try {
            console.log(`➡️ Fetching from: ${MONOLITH_URL}/api/bookings?userId=${userId}`);
            const response = await fetch(`${MONOLITH_URL}/api/bookings?userId=${userId}`);
            console.log(`⬅️ Response status: ${response.status}`);
            if (!response.ok) {
              console.error('❌ Monolith returned error:', response.status, await response.text());
              return [];
            }
            const body = await response.json();
            console.log('✅ Received bookings:', body);
            return body.map(b => ({
              id: b.id?.toString() || 'unknown',
              userId: b.userId || 'unknown',
              hotelId: b.hotelId || 'unknown',
              promoCode: b.promoCode || null,
              discountPercent: parseFloat(b.discountPercent) || 0.0
            }));
          } catch (error) {
            console.error('💥 Fetch error:', error.message);
            return [];
          }
        },
  },
};

const server = new ApolloServer({
  schema: buildSubgraphSchema([{ typeDefs, resolvers }]),
});

startStandaloneServer(server, {
  listen: { port: 4001 },
  context: async ({ req }) => ({ req }),
}).then(() => {
  console.log('✅ Booking subgraph ready at http://localhost:4001/');
});