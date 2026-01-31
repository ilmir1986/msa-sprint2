import { ApolloServer } from '@apollo/server';
import { startStandaloneServer } from '@apollo/server/standalone';
import { buildSubgraphSchema } from '@apollo/subgraph';
import gql from 'graphql-tag';
import DataLoader from 'dataloader';
import fetch from 'node-fetch';

const MONOLITH_URL = 'http://hotelio-monolith:8080';


// Функция для получения одного отеля (для параллельных вызовов)
async function fetchHotel(id) {
  try {
    const response = await fetch(`${MONOLITH_URL}/api/hotels/${id}`);
    if (!response.ok) {
      console.warn(`Hotel ${id} not found`);
      return null;
    }
    const hotel = await response.json();
    return {
      id: hotel.id.toString(),
      name: hotel.name || 'Unknown',
      city: hotel.city || 'Unknown',
      stars: hotel.stars || 0
    };
  } catch (error) {
    console.error(`Error fetching hotel ${id}:`, error);
    return null;
  }
}

// Batch-функция для DataLoader
async function batchHotels(ids) {
  // Выполняем параллельные запросы (можно заменить на batch-endpoint позже)
  const promises = ids.map(id => fetchHotel(id));
  const hotels = await Promise.all(promises);
  // Создаём map для сохранения порядка и обработки missing
  const hotelMap = new Map();
  hotels.forEach((hotel, index) => {
    hotelMap.set(ids[index], hotel);
  });
  // Возвращаем в том же порядке, что и ids
  return ids.map(id => hotelMap.get(id));
}

const typeDefs = gql`
  type Hotel @key(fields: "id") {
    id: ID!
    name: String
    city: String
    stars: Int
  }

  type Query {
    hotelsByIds(ids: [ID!]!): [Hotel]
  }
`;

const resolvers = {
  Hotel: {
    __resolveReference: async (reference, { hotelLoader }) => {
      // Используем DataLoader для батчинга и кэширования
      return hotelLoader.load(reference.id);
    },
  },
  Query: {
    hotelsByIds: async (_, { ids }) => {
      // Прямой batch-вызов (используется gateway'ом при необходимости)
      const loader = new DataLoader(batchHotels);
      const hotels = await loader.loadMany(ids);
      return hotels.filter(h => h !== null); // фильтруем не найденные
    },
  },
};

const server = new ApolloServer({
  schema: buildSubgraphSchema([{ typeDefs, resolvers }]),
});

startStandaloneServer(server, {
  listen: { port: 4002 },
  context: async () => {
    // Инициализируем DataLoader на каждый запрос
    return {
      hotelLoader: new DataLoader(batchHotels)
    };
  }
}).then(() => {
  console.log('✅ Hotel subgraph ready at http://localhost:4002/');
});