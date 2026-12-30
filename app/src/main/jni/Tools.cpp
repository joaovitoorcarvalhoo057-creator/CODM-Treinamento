#include "Tools.h"
#include <cstdio>
#include <cstdlib>
#include <string>
#include <sys/types.h>
#include <sys/uio.h>
#include <unistd.h>
#include <sys/syscall.h>
#include <mutex>

#if defined(__arm__)
#define process_vm_readv_syscall 376
#define process_vm_writev_syscall 377
#elif defined(__aarch64__)
#define process_vm_readv_syscall 270
#define process_vm_writev_syscall 271
#elif defined(__i386__)
#define process_vm_readv_syscall 347
#define process_vm_writev_syscall 348
#else
#define process_vm_readv_syscall 310
#define process_vm_writev_syscall 311
#endif

static int target_pid = -1; 
static std::once_flag pid_init_flag;

int encontrarPID() {
    FILE* pipe = popen("pidof com.activision.callofduty.shooter", "r");
    if (!pipe) return -1;
    int pid = -1;
    fscanf(pipe, "%d", &pid);
    pclose(pipe);
    return pid;
}

ssize_t process_v(pid_t __pid, const struct iovec *__local_iov, unsigned long __local_iov_count, const struct iovec *__remote_iov, unsigned long __remote_iov_count, unsigned long __flags, bool iswrite) {
    return syscall((iswrite ? process_vm_writev_syscall : process_vm_readv_syscall), __pid, __local_iov, __local_iov_count, __remote_iov, __remote_iov_count, __flags);
}

bool pvm(void *address, void *buffer, size_t size, bool write = false) {
    struct iovec local[1];
    struct iovec remote[1];

    local[0].iov_base = buffer;
    local[0].iov_len = size;
    remote[0].iov_base = address;
    remote[0].iov_len = size;

    std::call_once(pid_init_flag, []() {
        target_pid = encontrarPID();
    });

    if (target_pid == -1) return false;

    ssize_t bytes = process_v(target_pid, local, 1, remote, 1, 0, write);
    return bytes == size;
}

void Tools::Hook(void *target, void *replace, void **backup) {
    unsigned long page_size = sysconf(_SC_PAGESIZE);
    uintptr_t aligned = ((uintptr_t)target / page_size) * page_size;
    
    if (mprotect((void*)aligned, page_size, PROT_READ | PROT_WRITE | PROT_EXEC) == 0) {
        MSHookFunction(target, replace, backup);
    }
}

bool Tools::Read(void *addr, void *buffer, size_t length) {
    return memcpy(buffer, addr, length) != 0;
}

bool Tools::Write(void *addr, void *buffer, size_t length) {
    return memcpy(addr, buffer, length) != 0;
}

bool Tools::ReadAddr(void *addr, void *buffer, size_t length) {
    unsigned long page_size = sysconf(_SC_PAGESIZE);
    uintptr_t aligned = ((uintptr_t)addr / page_size) * page_size;
    return mprotect((void*)aligned, page_size, PROT_READ | PROT_WRITE | PROT_EXEC) == 0 && memcpy(buffer, addr, length) != 0;
}
