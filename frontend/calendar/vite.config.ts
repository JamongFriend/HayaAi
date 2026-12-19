import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// 개발: `npm run dev` → http://localhost:5173
//   /api 요청은 Spring Boot(app-calendar, 127.0.0.1:8080)로 넘긴다 → 같은 출처처럼 동작해서 CORS 설정이 필요 없다.
// 배포: app-calendar 를 빌드하면 Gradle 이 `npm run build` → dist/ 를 앱 jar 의 static/ 에 넣는다 → Spring Boot 가 화면까지 제공.
//   데스크톱 앱(desktop/calendar)도 같은 dist/ 를 exe 안에 넣는다. public/starting.html 은 앱이 서버를 켜는 동안 보이는 화면.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      // changeOrigin: false → 서버가 보는 주소(Host)도 localhost:5173 이라 같은 출처로 여긴다. true 면 CORS 로 막힌다
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: false },
    },
  },
})
