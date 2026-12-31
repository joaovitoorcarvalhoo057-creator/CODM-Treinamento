#include "Tools.h"
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <unistd.h>
#include <sys/ptrace.h>
#include <elf.h>
#include <random>
#include <algorithm>

// Assumindo que o Substrate está disponível ou que as funções de hook serão resolvidas pelo linker
// Se você não estiver usando Substrate real, comente a linha abaixo e implemente Hook manualmente se necessário
// #include <substrate.h>

namespace Tools {

    // ================================================================================================================================ //
    // HOOKING (SUBSTRATE)
    // ================================================================================================================================
    void Hook(void *target, void *replace, void **backup) {
        // MSVCRT/MSVC não têm MSHookFunction, mas no NDK com Substrate, usamos MSHookFunction
        // Se o Substrate não estiver linkado corretamente, isso causará erro de linker.
        // Alternativa manual: Usar ptrace ou inline hooking manual.
        // Para este projeto, assumiremos que o Substrate está disponível.
        MSHookFunction(target, replace, backup);
    }

    // ================================================================================================================================ //
    // LEITURA/ESCRITA DIRETA (MEMÓRIA LOCAL)
    // ================================================================================================================================
    bool Read(void *addr, void *buffer, size_t length) {
        if (!addr || !buffer) return false;
        memcpy(buffer, addr, length);
        return true;
    }

    bool Write(void *addr, void *buffer, size_t length) {
        if (!addr || !buffer) return false;
        memcpy(addr, buffer, length);
        return true;
    }

    // ================================================================================================================================ //
    // LEITURA/ESCRITA REMOTA (VIA /proc/self/mem ou process ID)
    // Útil para ler memória de outros processos ou para robustez contra corrompimento local
    // ================================================================================================================================
    bool ReadAddr(void *addr, void *buffer, size_t length) {
        if (!addr || !buffer) return false;
        // Em Android, /proc/self/mem é a forma mais rápida para ler memória do próprio processo
        // de forma segura contra alguns tipos de corrupção de stack.
        int fd = open("/proc/self/mem", O_RDONLY);
        if (fd < 0) return false;
        
        off_t offset = (off_t)addr;
        ssize_t bytes_read = pread(fd, buffer, length, offset);
        close(fd);
        return bytes_read == (ssize_t)length;
    }

    bool WriteAddr(void *addr, void *buffer, size_t length) {
        if (!addr || !buffer) return false;
        int fd = open("/proc/self/mem", O_RDWR);
        if (fd < 0) return false;
        
        off_t offset = (off_t)addr;
        ssize_t bytes_written = pwrite(fd, buffer, length, offset);
        close(fd);
        return bytes_written == (ssize_t)length;
    }

    // ================================================================================================================================ //
    // PVM (PROTECTED VIRTUAL MEMORY) - LEITURA/ESCRITA COM PROTEÇÃO
    // Esta função geralmente é usada para ler/escrever memória que pode ter sido protegida
    // por ASLR ou por mecanismos de segurança do jogo.
    // Implementação simplificada: Tenta leitura direta, se falhar, tenta via /proc
    // ================================================================================================================================
    bool PVM_ReadAddr(void *addr, void *buffer, size_t length) {
        if (!addr || !buffer) return false;
        
        // Tenta leitura direta primeiro (mais rápido)
        if (IsPtrValid(addr)) {
            memcpy(buffer, addr, length);
            return true;
        }
        
        // Fallback para /proc/self/mem
        return ReadAddr(addr, buffer, length);
    }

    bool PVM_WriteAddr(void *addr, void *buffer, size_t length) {
        if (!addr || !buffer) return false;
        
        // Tenta escrita direta primeiro
        if (IsPtrValid(addr)) {
            memcpy(addr, buffer, length);
            return true;
       
